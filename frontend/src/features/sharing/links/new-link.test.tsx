import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { NewLink } from "./new-link";
import { someLink } from "@/test/some-link";

function openForm() {
    render(<NewLink username="raj" />, { wrapper: QueryProvider });

    return userEvent.setup();
}

const createButton = () =>
    screen.getByRole("button", { name: "Create short link" });
const openOptions = () => screen.getByRole("button", { name: "Options" });
const refuseWith = (code: string, detail: string, status = 400) => ({
    status,
    body: { code, detail },
});

test("only an address is needed", async () => {
    const requests = fakeBackend({ status: 201, body: someLink });
    const user = openForm();

    await user.type(
        screen.getByLabelText("Long address"),
        " goa-hotels.example/rooms {Enter}",
    );

    const copy = await screen.findByRole("button", { name: "Copy link" });
    expect(copy).toHaveFocus();
    expect(screen.getByText("veryplace.example/s/k7m2xq9r")).toBeVisible();
    expect(requests).toEqual([
        { path: "/links", body: { targetUrl: "goa-hotels.example/rooms" } },
    ]);

    await user.click(copy);
    expect(await navigator.clipboard.readText()).toBe(someLink.shortUrl);
});

test("sends the options that the user chose", async () => {
    const requests = fakeBackend({ status: 201, body: someLink });
    const user = openForm();

    await fillIn(user, "Long address", "example.com");
    await user.click(openOptions());
    await fillIn(user, "Name", "Goa Trip");
    await fillIn(user, "Password", "goa 2026");
    await fillIn(user, "Open limit", "10");
    await user.click(createButton());

    await screen.findByText("Your short link is ready");
    expect(requests[0].body).toEqual({
        targetUrl: "example.com",
        name: "goa-trip",
        password: "goa 2026",
        maxOpens: 10,
    });
});

test("the form is empty for the next link", async () => {
    fakeBackend({ status: 201, body: someLink });
    const user = openForm();

    await fillIn(user, "Long address", "example.com");
    await user.click(createButton());
    await user.click(
        await screen.findByRole("button", { name: "Create another" }),
    );

    expect(screen.getByLabelText("Long address")).toHaveValue("");
    expect(screen.getByLabelText("Long address")).toHaveFocus();
});

test("an empty address sends nothing", async () => {
    const requests = fakeBackend();
    const user = openForm();

    await user.click(createButton());

    expect(await screen.findByText("Enter a web address.")).toBeVisible();
    expect(requests).toEqual([]);
});

test.each([
    "INVALID_LINK_TARGET",
    "LINK_TARGET_ON_VERYPLACE",
    "LINK_TARGET_TOO_LONG",
])("%s is shown next to the address", async (code) => {
    fakeBackend(refuseWith(code, "Enter another address."));
    const user = openForm();

    await fillIn(user, "Long address", "http://router");
    await user.click(createButton());

    expect(await screen.findByText("Enter another address.")).toBeVisible();
    expect(screen.getByLabelText("Long address")).toHaveFocus();
    expect(screen.getByLabelText("Long address")).toBeInvalid();
});

test("a dangerous website is refused, and the warning says who found it", async () => {
    fakeBackend(refuseWith("LINK_TARGET_DANGEROUS", "It may be dangerous."));
    const user = openForm();

    await fillIn(user, "Long address", "bad.example");
    await user.click(createButton());

    expect(await screen.findByText("It may be dangerous.")).toBeVisible();
    expect(screen.getByLabelText("Long address")).toBeInvalid();
    expect(
        screen.getByRole("link", { name: "Advisory provided by Google" }),
    ).toBeVisible();
});

test.each([
    ["SHARE_NAME_TAKEN", "Name", "goa"],
    ["INVALID_OPEN_LIMIT", "Open limit", "5"],
])("%s is shown next to %s", async (code, label, typed) => {
    fakeBackend(refuseWith(code, "Choose another one."));
    const user = openForm();

    await fillIn(user, "Long address", "example.com");
    await user.click(openOptions());
    await fillIn(user, label, typed);
    await user.click(createButton());

    expect(await screen.findByText("Choose another one.")).toBeVisible();
    expect(screen.getByLabelText(label)).toBeInvalid();
});

test("an end date that the backend refuses is shown next to the choices", async () => {
    fakeBackend(refuseWith("INVALID_END_DATE", "Choose an end date."));
    const user = openForm();

    await fillIn(user, "Long address", "example.com");
    await user.click(openOptions());
    await user.click(screen.getByRole("radio", { name: "1 hour" }));
    await user.click(createButton());

    expect(await screen.findByText("Choose an end date.")).toBeVisible();
});

test("a new account that shared a lot gets the reason", async () => {
    fakeBackend(
        refuseWith("NEW_ACCOUNT_LIMIT", "New accounts can share 20.", 429),
    );
    const user = openForm();

    await fillIn(user, "Long address", "example.com");
    await user.click(createButton());

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "New accounts can share 20.",
    );
    expect(screen.getByLabelText("Long address")).toHaveValue("example.com");
});
