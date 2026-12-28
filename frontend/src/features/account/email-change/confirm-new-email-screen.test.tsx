import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { openFreshPage } from "@/lib/fresh-page";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { ConfirmNewEmailScreen } from "./confirm-new-email-screen";

vi.mock("@/lib/fresh-page");

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

const waiting = {
    status: 200,
    body: { newEmail: "new@example.com", nextChangeAt: null },
};

beforeEach(() => openAddress("/confirm-new-email#token=code-1"));

function openAddress(address: string) {
    window.history.replaceState(null, "", address);
}

function openPage() {
    render(
        <LoginWatcher account={asha}>
            <ConfirmNewEmailScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const confirmButton = () =>
    screen.findByRole("button", { name: "Confirm new email" });

test("one click confirms the new email", async () => {
    const requests = fakeBackend(
        waiting,
        { status: 204 },
        { status: 200, body: { ...asha, email: "new@example.com" } },
    );
    const user = openPage();
    expect(await screen.findByText(/new@example.com/)).toBeVisible();
    // The code is not in the address bar, where others could see it.
    expect(window.location.href).toMatch(/\/confirm-new-email$/);
    // Opening the page alone changes nothing.
    expect(requests).toHaveLength(1);

    await user.click(await confirmButton());

    expect(
        await screen.findByRole("heading", { name: "Your new email works" }),
    ).toHaveFocus();
    expect(requests[1]).toEqual({
        path: "/auth/confirm-email-change",
        body: { token: "code-1" },
    });
    // The rest of the app gets the new email too.
    expect(requests[2].path).toBe("/accounts/me");
});

test("an old link leads to the settings", async () => {
    fakeBackend(waiting, {
        status: 400,
        body: { code: "INVALID_EMAIL_CHANGE_LINK", detail: "Not valid." },
    });
    const user = openPage();

    await user.click(await confirmButton());

    expect(
        await screen.findByRole("heading", {
            name: "This link does not work",
        }),
    ).toHaveFocus();
    expect(screen.getByRole("link", { name: "Open settings" })).toHaveAttribute(
        "href",
        "/settings",
    );
});

test("a page without a code says that the link does not work", async () => {
    openAddress("/confirm-new-email");
    fakeBackend({
        status: 200,
        body: { newEmail: null, nextChangeAt: null },
    });

    openPage();

    expect(
        await screen.findByRole("heading", { name: "This link does not work" }),
    ).toBeVisible();
});

test("a login with Google loses the code, so the user opens the link again", async () => {
    openAddress("/confirm-new-email");
    fakeBackend(waiting);

    openPage();

    expect(
        await screen.findByRole("heading", { name: "Open the link once more" }),
    ).toBeVisible();
    expect(screen.getByText(/new@example.com/)).toBeVisible();
});

test("a link of another account offers to log out", async () => {
    fakeBackend(
        waiting,
        {
            status: 403,
            body: { code: "LINK_OF_ANOTHER_ACCOUNT", detail: "Not yours." },
        },
        { status: 204 },
    );
    const user = openPage();
    await user.click(await confirmButton());

    expect(
        await screen.findByRole("heading", {
            name: "This link is for another account",
        }),
    ).toHaveFocus();
    expect(screen.getByText(/asha@example.com/)).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Log out" }));

    // After the login with the right account, the user is back on this link.
    await waitFor(() =>
        expect(openFreshPage).toHaveBeenCalledWith(
            "/login?next=%2Fconfirm-new-email#token=code-1",
        ),
    );
});

test("without internet, the user can try again", async () => {
    fakeBackend(waiting, "no connection", { status: 204 }, "no answer yet");
    const user = openPage();

    await user.click(await confirmButton());
    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Check your internet connection",
    );

    await user.click(await confirmButton());

    expect(
        await screen.findByRole("heading", { name: "Your new email works" }),
    ).toBeVisible();
});
