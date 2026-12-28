import { render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { beforeEach, expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { ConfirmEmailScreen } from "./confirm-email-screen";

const invalidLink = {
    status: 400,
    body: {
        code: "INVALID_VERIFICATION_LINK",
        detail: "This link is no longer valid. Ask for a new one.",
    },
};

beforeEach(() => openAddress("/confirm-email#token=code-1"));

function openAddress(address: string) {
    window.history.replaceState(null, "", address);
}

function openPage() {
    render(<ConfirmEmailScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

async function confirm(user: UserEvent) {
    await fillIn(user, "Password", "blue river");
    await user.click(screen.getByRole("button", { name: "Confirm email" }));
}

test("the code from the link and the password confirm the email", async () => {
    const requests = fakeBackend({ status: 204 });
    const user = openPage();

    await confirm(user);

    expect(
        await screen.findByRole("heading", { name: "Your email is confirmed" }),
    ).toHaveFocus();
    expect(screen.getByRole("link", { name: "Log in" })).toHaveAttribute(
        "href",
        "/login",
    );
    expect(requests).toEqual([
        {
            path: "/auth/verify-email",
            body: { token: "code-1", password: "blue river" },
        },
    ]);
});

test("the code does not stay in the address", () => {
    openPage();

    expect(window.location.href).toMatch(/\/confirm-email$/);
});

test("without a password, nothing is sent", async () => {
    const requests = fakeBackend();
    const user = openPage();

    await user.click(screen.getByRole("button", { name: "Confirm email" }));

    expect(await screen.findByText("Enter your password.")).toBeVisible();
    expect(requests).toEqual([]);
});

test("after a wrong password, the user can try again", async () => {
    const requests = fakeBackend(
        {
            status: 400,
            body: { code: "WRONG_PASSWORD", detail: "Not this password." },
        },
        { status: 204 },
    );
    const user = openPage();

    await confirm(user);

    expect(await screen.findByText("Not this password.")).toBeVisible();
    expect(screen.getByLabelText("Password")).toBeInvalid();
    expect(screen.getByLabelText("Password")).toHaveFocus();

    await user.click(screen.getByRole("button", { name: "Confirm email" }));

    await screen.findByRole("heading", { name: "Your email is confirmed" });
    expect(requests).toHaveLength(2);
});

test("a link that is too old leads to a new one", async () => {
    const requests = fakeBackend(invalidLink, { status: 202 });
    const user = openPage();

    await confirm(user);
    expect(
        await screen.findByRole("heading", { name: "Ask for a new link" }),
    ).toHaveFocus();

    await fillIn(user, "Email", "asha@example.com");
    await user.click(screen.getByRole("button", { name: "Send link" }));

    expect(
        await screen.findByRole("heading", { name: "Check your email" }),
    ).toHaveFocus();
    // Nobody can find out here who has an account.
    expect(screen.getByText(/^If/)).toHaveTextContent(
        "If asha@example.com still needs to be confirmed, we sent a link.",
    );
    expect(requests[1]).toEqual({
        path: "/auth/resend-verification",
        body: { email: "asha@example.com" },
    });
});

test.each([
    { address: "/confirm-email", problem: "no code" },
    { address: "/confirm-email#token=", problem: "an empty code" },
    { address: "/confirm-email#other=1", problem: "something else" },
])(
    "with $problem in the address, the user can ask for a link",
    ({ address }) => {
        openAddress(address);
        openPage();

        expect(
            screen.getByRole("heading", { name: "Ask for a new link" }),
        ).toBeVisible();
        expect(screen.queryByLabelText("Password")).not.toBeInTheDocument();
    },
);

test("a code that the backend cannot read counts as an old link", async () => {
    fakeBackend({
        status: 400,
        body: {
            code: "VALIDATION_FAILED",
            detail: "Some fields are not correct.",
            errors: [{ field: "token", message: "is too long" }],
        },
    });
    const user = openPage();

    await confirm(user);

    expect(
        await screen.findByRole("heading", { name: "Ask for a new link" }),
    ).toBeVisible();
});
