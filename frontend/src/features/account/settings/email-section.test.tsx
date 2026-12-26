import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { usualAccount } from "@/test/asha";
import { fakeBackend } from "@/test/fake-backend";
import { EmailSection } from "./email-section";

const asha = {
    id: "1",
    name: "Asha",
    email: "asha@example.com",
    username: "asha",
    hasPassword: true,
    ...usualAccount,
};

const nothingWaits = {
    status: 200,
    body: { newEmail: null, nextChangeAt: null },
};

const waiting = {
    status: 202,
    body: { newEmail: "new@example.com", nextChangeAt: null },
};

function openEmailSection(hasPassword = true) {
    render(
        <LoginWatcher account={{ ...asha, hasPassword }}>
            <EmailSection />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

type User = ReturnType<typeof openEmailSection>;

const button = (name: string) => screen.getByRole("button", { name });
const heading = () => screen.getByRole("heading", { name: "Email" });
const newEmail = () => screen.getByLabelText("New email");
const currentPassword = () => screen.getByLabelText("Current password");

async function askForNewEmail(user: User, email = "new@example.com") {
    await user.click(button("Change email"));
    await user.type(newEmail(), email);
    await user.type(currentPassword(), "my secret");
    await user.click(button("Send link"));
}

test("the form opens with a click and has the focus", async () => {
    fakeBackend(nothingWaits);
    const user = openEmailSection();
    expect(screen.getByText("asha@example.com")).toBeVisible();

    await user.click(button("Change email"));

    expect(newEmail()).toHaveFocus();
    expect(newEmail()).toHaveAttribute("autocomplete", "email");
    expect(currentPassword()).toHaveAttribute(
        "autocomplete",
        "current-password",
    );
});

test("closing the form gives the focus back to the button", async () => {
    fakeBackend(nothingWaits);
    const user = openEmailSection();
    await user.click(button("Change email"));

    await user.click(button("Cancel"));

    expect(button("Change email")).toHaveFocus();
});

test("sends a link and says which email waits", async () => {
    const requests = fakeBackend(nothingWaits, waiting);
    const user = openEmailSection();

    await askForNewEmail(user, " new@example.com ");

    const message = await screen.findByRole("status");
    expect(message).toHaveTextContent("Waiting for new@example.com");
    expect(requests[1]).toEqual({
        path: "/accounts/me/email-change",
        body: { newEmail: "new@example.com", currentPassword: "my secret" },
    });
    // The old email still works.
    expect(screen.getByText("asha@example.com")).toBeVisible();
    // The form had the focus, so it must not get lost.
    expect(heading()).toHaveFocus();
});

test("shows a change that already waits, and can cancel it", async () => {
    const requests = fakeBackend({ ...waiting, status: 200 }, { status: 204 });
    const user = openEmailSection();
    await screen.findByText(/new@example.com/);

    await user.click(button("Cancel change"));

    expect(await screen.findByText("Change canceled")).toBeVisible();
    expect(requests[1].path).toBe("/accounts/me/email-change");
    expect(screen.queryByText(/new@example.com/)).not.toBeInTheDocument();
    expect(button("Change email")).toBeVisible();
    expect(heading()).toHaveFocus();
});

test("says when a change could not be canceled", async () => {
    fakeBackend({ ...waiting, status: 200 }, "no connection");
    const user = openEmailSection();
    await screen.findByText(/new@example.com/);

    await user.click(button("Cancel change"));

    expect(await screen.findByText("The change is not canceled")).toBeVisible();
    expect(screen.getByText(/new@example.com/)).toBeVisible();
});

test.each([
    ["SAME_EMAIL", "This is already your email.", "New email"],
    [
        "WRONG_CURRENT_PASSWORD",
        "This is not your current password.",
        "Current password",
    ],
])("shows %s next to its input", async (code, detail, label) => {
    fakeBackend(nothingWaits, { status: 400, body: { code, detail } });
    const user = openEmailSection();

    await askForNewEmail(user);

    await waitFor(() =>
        expect(screen.getByLabelText(label)).toHaveAccessibleDescription(
            detail,
        ),
    );
    expect(screen.getByLabelText(label)).toHaveFocus();
});

test("checks the email and the password before it sends them", async () => {
    const requests = fakeBackend(nothingWaits);
    const user = openEmailSection();

    await user.click(button("Change email"));
    await user.type(newEmail(), "no-at-sign");
    await user.click(button("Send link"));

    expect(await screen.findByText(/Enter the full email/)).toBeVisible();
    expect(screen.getByText("Enter your password.")).toBeVisible();
    expect(requests).toHaveLength(1);
});

test("after a change, says when the next one is possible", async () => {
    fakeBackend({
        status: 200,
        body: { newEmail: null, nextChangeAt: "2027-01-01T10:00:00Z" },
    });
    openEmailSection();

    expect(await screen.findByText(/again after 1 January 2027/)).toBeVisible();
    expect(
        screen.queryByRole("button", { name: "Change email" }),
    ).not.toBeInTheDocument();
});

test("notices that the email was changed on another device", async () => {
    fakeBackend(
        nothingWaits,
        {
            status: 409,
            body: {
                code: "EMAIL_CHANGED_RECENTLY",
                detail: "Only once every 7 days.",
            },
        },
        { status: 200, body: { ...asha, email: "other@example.com" } },
        {
            status: 200,
            body: { newEmail: null, nextChangeAt: "2027-01-01T10:00:00Z" },
        },
    );
    const user = openEmailSection();

    await askForNewEmail(user);

    expect(await screen.findByText("other@example.com")).toBeVisible();
    expect(await screen.findByText(/again after 1 January/)).toBeVisible();
    expect(screen.queryByLabelText("New email")).not.toBeInTheDocument();
});

test("a user who only logs in with Google chooses a password first", () => {
    fakeBackend(nothingWaits);

    openEmailSection(false);

    expect(screen.getByText(/first choose a password/)).toBeVisible();
    expect(
        screen.queryByRole("button", { name: "Change email" }),
    ).not.toBeInTheDocument();
});
