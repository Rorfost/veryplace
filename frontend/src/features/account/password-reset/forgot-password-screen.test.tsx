import { render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { ForgotPasswordScreen } from "./forgot-password-screen";

function openPage() {
    render(<ForgotPasswordScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

async function askForLink(user: UserEvent, email = "asha@example.com") {
    await fillIn(user, "Email", email);
    await user.click(screen.getByRole("button", { name: "Send link" }));
}

test("the user gets a link at the email of the account", async () => {
    const requests = fakeBackend({ status: 202 });
    const user = openPage();

    await askForLink(user);

    expect(
        await screen.findByRole("heading", { name: "Check your email" }),
    ).toHaveFocus();
    expect(screen.getByRole("main")).toHaveTextContent(
        "We sent a link to asha@example.com. It works for 1 hour, and only for this account.",
    );
    expect(requests).toEqual([
        {
            path: "/auth/forgot-password",
            body: { email: "asha@example.com" },
        },
    ]);
});

test("without an account, the page says it clearly and does not send anything", async () => {
    fakeBackend({
        status: 404,
        body: {
            code: "NO_ACCOUNT",
            detail: "There is no VeryPlace account with this email.",
        },
    });
    const user = openPage();

    await askForLink(user, "nobody@example.com");

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "There is no VeryPlace account with this email.",
    );
    expect(screen.getByLabelText("Email")).toHaveFocus();
    expect(screen.getByLabelText("Email")).toBeInvalid();
    expect(
        screen.queryByRole("heading", { name: "Check your email" }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Create one" })).toHaveAttribute(
        "href",
        "/signup",
    );
});

test("a wrong email shows a message, without a request", async () => {
    const requests = fakeBackend();
    const user = openPage();

    await askForLink(user, "asha");

    expect(
        await screen.findByText(
            "Enter the full email address, such as raj@example.com.",
        ),
    ).toBeVisible();
    expect(screen.getByLabelText("Email")).toHaveFocus();
    expect(requests).toEqual([]);
});

test("after too many tries, the user sees how long to wait", async () => {
    fakeBackend({
        status: 429,
        body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
        headers: { "Retry-After": "300" },
    });
    const user = openPage();

    await askForLink(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Try again in 5 minutes.",
    );
});

test("after a mistake in the email, the user can go back and change it", async () => {
    fakeBackend({ status: 202 });
    const user = openPage();

    await askForLink(user);
    await user.click(
        await screen.findByRole("button", { name: "Use another email" }),
    );

    expect(screen.getByLabelText("Email")).toHaveValue("asha@example.com");
});
