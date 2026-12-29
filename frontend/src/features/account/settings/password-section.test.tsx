import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { PasswordSection } from "./password-section";

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

function openPasswordSection(hasPassword = true) {
    render(
        <LoginWatcher account={{ ...asha, hasPassword }}>
            <PasswordSection />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

type User = ReturnType<typeof openPasswordSection>;

const button = (name: string) => screen.getByRole("button", { name });
const currentPassword = () => screen.getByLabelText("Current password");
const newPassword = () => screen.getByLabelText("New password");

/** The first button opens the form, and the one in the form has the same name. */
async function change(user: User, from: string, to: string) {
    await user.click(button("Change password"));
    await user.type(currentPassword(), from);
    await user.type(newPassword(), to);
    await user.click(button("Change password"));
}

const refusedWith = (code: string, detail: string) => ({
    status: 400,
    body: { code, detail },
});

test("the form opens with a click and has the focus", async () => {
    fakeBackend();
    const user = openPasswordSection();
    expect(screen.queryByLabelText("Current password")).not.toBeInTheDocument();

    await user.click(button("Change password"));

    expect(currentPassword()).toHaveFocus();
    expect(currentPassword()).toHaveAttribute(
        "autocomplete",
        "current-password",
    );
    expect(newPassword()).toHaveAttribute("autocomplete", "new-password");
});

test("saves the new password and closes the form", async () => {
    const requests = fakeBackend({ status: 204 });
    const user = openPasswordSection();

    await change(user, "old secret", "new secret");

    expect(await screen.findByText("Password changed")).toBeVisible();
    expect(requests).toEqual([
        {
            path: "/accounts/me/password",
            body: { currentPassword: "old secret", newPassword: "new secret" },
        },
    ]);
    expect(screen.queryByLabelText("New password")).not.toBeInTheDocument();
    // The form had the focus, so it must not get lost.
    expect(button("Change password")).toHaveFocus();
});

test("cancel closes the form and forgets what was typed", async () => {
    const requests = fakeBackend();
    const user = openPasswordSection();
    await user.click(button("Change password"));
    await user.type(currentPassword(), "old secret");

    await user.click(button("Cancel"));

    expect(button("Change password")).toHaveFocus();
    expect(requests).toHaveLength(0);

    await user.click(button("Change password"));
    expect(currentPassword()).toHaveValue("");
});

test("checks both passwords before it sends them", async () => {
    const requests = fakeBackend();
    const user = openPasswordSection();
    await user.click(button("Change password"));

    await user.type(newPassword(), "short");
    await user.click(button("Change password"));

    expect(await screen.findByText("Enter your password.")).toBeVisible();
    expect(screen.getByText("Use at least 6 characters.")).toBeVisible();
    expect(requests).toHaveLength(0);
});

test.each([
    {
        code: "WRONG_CURRENT_PASSWORD",
        message: "This is not your current password. Try again.",
        input: currentPassword,
    },
    {
        code: "LEAKED_PASSWORD",
        message: "This password was found in a data leak.",
        input: newPassword,
    },
    {
        code: "SAME_PASSWORD",
        message: "This is already your password.",
        input: newPassword,
    },
])("shows $code next to its input", async ({ code, message, input }) => {
    fakeBackend(refusedWith(code, message));
    const user = openPasswordSection();

    await change(user, "old secret", "new secret");

    await waitFor(() => expect(input()).toBeInvalid());
    expect(input()).toHaveAccessibleDescription(message);
    expect(input()).toHaveFocus();
});

test("too many tries show above the form", async () => {
    fakeBackend({
        status: 429,
        headers: { "Retry-After": "90" },
        body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
    });
    const user = openPasswordSection();

    await change(user, "old secret", "new secret");

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Too many tries. Try again in 2 minutes.",
    );
    expect(newPassword()).toHaveValue("new secret");
});

test("the link for a forgotten password only goes to the own email", async () => {
    const requests = fakeBackend({ status: 202 });
    const user = openPasswordSection();

    await user.click(button("Forgot password?"));

    expect(await screen.findByRole("status")).toHaveTextContent(
        "We sent a link to asha@example.com.",
    );
    expect(requests).toEqual([
        { path: "/auth/forgot-password", body: { email: "asha@example.com" } },
    ]);
    // Nobody can type another address here.
    expect(screen.queryByRole("textbox")).not.toBeInTheDocument();
    expect(button("Send again in 60 s")).toHaveFocus();
});

test("someone who forgot the current password in the form gets the same link", async () => {
    const requests = fakeBackend({ status: 202 });
    const user = openPasswordSection();
    await user.click(button("Change password"));

    await user.click(button("Forgot password?"));

    expect(await screen.findByRole("status")).toHaveTextContent(
        "We sent a link to asha@example.com.",
    );
    expect(requests).toEqual([
        { path: "/auth/forgot-password", body: { email: "asha@example.com" } },
    ]);
});

test("a user who only logs in with Google gets a link by email", async () => {
    const requests = fakeBackend({ status: 202 });
    const user = openPasswordSection(false);
    expect(
        screen.queryByRole("button", { name: "Change password" }),
    ).not.toBeInTheDocument();
    expect(screen.getByText("asha@example.com")).toBeVisible();

    await user.click(button("Send link"));

    expect(await screen.findByRole("status")).toHaveTextContent(
        "We sent a link to asha@example.com.",
    );
    expect(requests).toEqual([
        { path: "/auth/forgot-password", body: { email: "asha@example.com" } },
    ]);
    // It keeps the focus while it waits, so it is not really disabled for the browser.
    expect(button("Send again in 60 s")).toHaveAttribute(
        "aria-disabled",
        "true",
    );
    expect(button("Send again in 60 s")).toHaveFocus();
});

test("says when the link could not be sent", async () => {
    fakeBackend("no connection");
    const user = openPasswordSection(false);

    await user.click(button("Send link"));

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Check your internet connection",
    );
    expect(button("Send link")).toBeEnabled();
});
