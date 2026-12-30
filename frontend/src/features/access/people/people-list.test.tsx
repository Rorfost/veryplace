import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import {
    backend,
    installAccessApp,
    openAccessPage,
    personOf,
} from "@/test/access-app";
import { PeopleList } from "./people-list";

vi.mock("next/link", () => import("@/test/next-link"));

installAccessApp();

function open() {
    openAccessPage(<PeopleList thing={{ kind: "NOTE", itemId: "n1" }} />);

    return userEvent.setup();
}

const people = async () =>
    within(await screen.findByRole("list", { name: "People with access" }));

const field = () => screen.getByLabelText("Username or email");

const lastChange = () =>
    backend.requests.findLast(({ method }) => method !== "GET");

test("adds a person by username, with or without the @", async () => {
    const user = open();

    await user.type(field(), "@ravi_s{Enter}");

    expect(await (await people()).findByText("@ravi_s")).toBeVisible();
    expect(lastChange()).toMatchObject({
        path: "/access/NOTE/n1/people",
        body: { username: "ravi_s", right: "VIEW" },
    });
    expect(field()).toHaveValue("");
});

test("invites somebody by email, and never says if an account exists", async () => {
    const user = open();

    await user.type(field(), "ravi@example.com{Enter}");

    expect(await (await people()).findByText("ravi@example.com")).toBeVisible();
    expect((await people()).getByText("Invited")).toBeVisible();
    expect(lastChange()?.body).toEqual({
        email: "ravi@example.com",
        right: "VIEW",
    });
});

test("says at the field when nobody has the username", async () => {
    const user = open();

    await user.type(field(), "nobody{Enter}");

    expect(await screen.findByText("Nobody has this username.")).toBeVisible();
    expect(field()).toHaveValue("nobody");
});

test("changes what a person can do", async () => {
    backend.access.people = [personOf("Ravi")];
    const user = open();

    await user.click(
        await screen.findByRole("button", {
            name: "Ravi: Can view",
        }),
    );
    await user.click(
        await screen.findByRole("menuitemcheckbox", { name: /Can edit/ }),
    );

    expect(
        await screen.findByRole("button", {
            name: "Ravi: Can edit",
        }),
    ).toBeVisible();
    expect(lastChange()).toMatchObject({
        method: "PATCH",
        path: "/access/NOTE/n1/people/Ravi",
        body: { right: "EDIT" },
    });
});

test("removes a person, and Undo brings the person back", async () => {
    backend.access.people = [personOf("Ravi", { cameWithLink: true })];
    const user = open();
    expect(
        await (await people()).findByText("@ravi, came with the link"),
    ).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Ravi: Can view" }));
    await user.click(await screen.findByRole("menuitem", { name: /Remove/ }));

    expect(
        await screen.findByText("Ravi cannot open this anymore"),
    ).toBeVisible();
    expect((await people()).queryByText(/@ravi/)).toBeNull();

    await user.click(screen.getByRole("button", { name: "Undo" }));

    expect(await (await people()).findByText(/@ravi/)).toBeVisible();
});

test("names the collections that open it for more people", async () => {
    backend.access.through = [
        { id: "goa", name: "Goa", people: 3, hasLink: true },
    ];
    open();

    expect(await screen.findByRole("link", { name: "Goa" })).toHaveAttribute(
        "href",
        "/collections/goa",
    );
    expect(
        screen.getByText(/3 people, and anyone with the link/),
    ).toBeVisible();
});
