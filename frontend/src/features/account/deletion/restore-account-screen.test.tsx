import { render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { beforeEach, expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { RestoreAccountScreen } from "./restore-account-screen";

beforeEach(() => openAddress("/restore-account#token=code-1"));

function openAddress(address: string) {
    window.history.replaceState(null, "", address);
}

function openPage() {
    render(<RestoreAccountScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

const restore = (user: UserEvent) =>
    user.click(screen.getByRole("button", { name: "Restore account" }));

const heading = (name: string) => screen.findByRole("heading", { name });

test("the code from the link brings the account back", async () => {
    const requests = fakeBackend({ status: 204 });
    const user = openPage();

    await restore(user);

    expect(await heading("Your account is back")).toHaveFocus();
    expect(screen.getByRole("link", { name: "Log in" })).toHaveAttribute(
        "href",
        "/login",
    );
    expect(
        screen.getByRole("link", { name: "choose a new password" }),
    ).toHaveAttribute("href", "/forgot-password");
    expect(requests).toEqual([
        { path: "/auth/restore-account", body: { token: "code-1" } },
    ]);
});

test("nothing happens before the click, and the code leaves the address", () => {
    const requests = fakeBackend();
    openPage();

    expect(window.location.href).toMatch(/\/restore-account$/);
    expect(requests).toEqual([]);
});

test.each([
    { code: "INVALID_RESTORE_LINK", detail: "This link is no longer valid." },
    {
        code: "VALIDATION_FAILED",
        detail: "Some fields are not correct.",
        errors: [{ field: "token", message: "is too long" }],
    },
])("$code shows how to get a new link", async (body) => {
    fakeBackend({ status: 400, body });
    const user = openPage();

    await restore(user);

    expect(await heading("This link does not work")).toHaveFocus();
    expect(screen.getByRole("link", { name: "Log in" })).toBeVisible();
});

test("without a code, the page does not offer to restore anything", async () => {
    openAddress("/restore-account");
    openPage();

    expect(await heading("This link does not work")).toBeVisible();
    expect(
        screen.queryByRole("button", { name: "Restore account" }),
    ).toBeNull();
});

test("after another problem, the user can try again", async () => {
    const requests = fakeBackend(
        {
            status: 429,
            body: { code: "TOO_MANY_REQUESTS", detail: "Wait a moment." },
        },
        { status: 204 },
    );
    const user = openPage();

    await restore(user);
    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Wait a moment.",
    );

    await restore(user);

    await heading("Your account is back");
    expect(requests).toHaveLength(2);
});
