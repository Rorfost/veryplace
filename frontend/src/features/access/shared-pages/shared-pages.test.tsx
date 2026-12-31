import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test, vi } from "vitest";
import {
    backend,
    installAccessApp,
    mia,
    openAccessPage,
    sharedThingOf,
} from "@/test/access-app";
import { SharedByMeScreen } from "./shared-by-me-screen";
import { SharedWithMeScreen } from "./shared-with-me-screen";

vi.mock("next/link", () => import("@/test/next-link"));
vi.mock("next/navigation", () => ({ usePathname: () => "/shared" }));

installAccessApp();

function openWithMe() {
    openAccessPage(<SharedWithMeScreen />);

    return userEvent.setup();
}

function openByMe() {
    openAccessPage(<SharedByMeScreen />);

    return userEvent.setup();
}

// With me

test("shows what others share, from whom, and what is new", async () => {
    backend.sharedWithMe = [
        sharedThingOf("Goa", { right: "EDIT", isNew: true }),
        sharedThingOf("Plan", { kind: "NOTE" }),
    ];
    openWithMe();

    const goa = await screen.findByRole("link", { name: "Goa" });
    expect(goa).toHaveAttribute("href", "/collections/item-Goa");
    expect(goa.closest("li")).toHaveTextContent("Mia (@mia_k)");
    expect(goa.closest("li")).toHaveTextContent("Can edit");
    expect(screen.getAllByText("New")).toHaveLength(1);
    expect(screen.queryByText(/Blocked people/)).toBeNull();
});

test("tells somebody without anything how others can add them", async () => {
    openWithMe();

    expect(
        await screen.findByText(/Nobody shares something with you yet/),
    ).toHaveTextContent("asha@example.com");
});

test("removes something from the list, and Undo brings it back", async () => {
    backend.sharedWithMe = [sharedThingOf("Goa")];
    const user = openWithMe();

    await user.click(
        await screen.findByRole("button", { name: "More for Goa" }),
    );
    await user.click(
        await screen.findByRole("menuitem", { name: "Remove from my list" }),
    );

    await waitFor(() =>
        expect(screen.queryByRole("link", { name: "Goa" })).toBeNull(),
    );
    await user.click(await screen.findByRole("button", { name: "Undo" }));

    expect(await screen.findByRole("link", { name: "Goa" })).toBeVisible();
});

test("blocks a person, and unblocks them later", async () => {
    backend.sharedWithMe = [sharedThingOf("Spam")];
    const user = openWithMe();

    await user.click(
        await screen.findByRole("button", { name: "More for Spam" }),
    );
    await user.click(
        await screen.findByRole("menuitem", { name: `Block @${mia.username}` }),
    );
    await user.click(await screen.findByText("Blocked people (1)"));
    await user.click(
        await screen.findByRole("button", { name: "Unblock Mia" }),
    );

    await waitFor(() =>
        expect(screen.queryByText(/^Blocked people/)).toBeNull(),
    );
});

test("reports something without opening it", async () => {
    backend.sharedWithMe = [sharedThingOf("Spam")];
    const user = openWithMe();

    await user.click(
        await screen.findByRole("button", { name: "More for Spam" }),
    );
    await user.click(await screen.findByRole("menuitem", { name: "Report" }));
    await user.click(await screen.findByRole("radio", { name: "Spam" }));
    await user.type(screen.getByLabelText("Details"), "Only advertising.");
    await user.click(screen.getByRole("button", { name: "Send report" }));

    expect(await screen.findByText("Your report has arrived")).toBeVisible();
    expect(backend.requests.at(-1)).toMatchObject({
        path: "/content-reports/things",
        body: { kind: "COLLECTION", itemId: "item-Spam", reason: "SPAM" },
    });
});

// By me

const goa = {
    kind: "COLLECTION" as const,
    itemId: "goa",
    name: "Goa",
    hasLink: true,
    canVisitorsEdit: true,
    links: 1,
    collects: false,
    people: 2,
    isClosed: false,
};

test("shows everything that others can open", async () => {
    backend.sharedByMe = {
        items: [goa],
        people: 2,
        openLinks: 3,
        openTexts: 1,
    };
    openByMe();

    const row = (await screen.findByRole("link", { name: "Goa" })).closest(
        "li",
    );
    expect(row).toHaveTextContent("2 people, and anyone with the link");
    expect(row).toHaveTextContent("With the link, people can edit it");
    expect(screen.getByText(/3 short links are open/)).toBeVisible();
    expect(screen.getByText(/1 text is open/)).toBeVisible();
});

test("closes something for everybody, and opens it again", async () => {
    backend.sharedByMe = {
        items: [goa],
        people: 2,
        openLinks: 0,
        openTexts: 0,
    };
    const user = openByMe();

    await user.click(await screen.findByRole("button", { name: "Close: Goa" }));

    expect(await screen.findByText("Closed for others")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Open again: Goa" }));

    expect(
        await screen.findByText("2 people, and anyone with the link"),
    ).toBeVisible();
    expect(
        backend.requests
            .filter(({ method }) => method !== "GET")
            .map(({ method, path }) => `${method} ${path}`),
    ).toEqual([
        "PUT /shared-by-me/COLLECTION/goa/closed",
        "DELETE /shared-by-me/COLLECTION/goa/closed",
    ]);
});
