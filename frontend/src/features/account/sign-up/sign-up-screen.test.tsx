import { act, render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { afterEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { SignUpScreen } from "./sign-up-screen";

afterEach(() => vi.useRealTimers());

function openPage() {
    render(<SignUpScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

async function signUp(user: UserEvent) {
    await fillIn(user, "Name", " Asha Rao ");
    await fillIn(user, "Email", "asha@example.com");
    await fillIn(user, "Password", "blue river");
    await user.click(screen.getByRole("button", { name: "Create account" }));
}

test("after the sign-up, the user is asked to open the email", async () => {
    const requests = fakeBackend({ status: 202 });
    const user = openPage();

    await signUp(user);

    expect(
        await screen.findByRole("heading", { name: "Check your email" }),
    ).toHaveFocus();
    expect(screen.getByText("asha@example.com")).toBeVisible();
    expect(requests).toEqual([
        {
            path: "/auth/signup",
            body: {
                name: "Asha Rao",
                email: "asha@example.com",
                password: "blue river",
            },
        },
    ]);
});

test("mistakes show at once, without a request", async () => {
    const requests = fakeBackend();
    const user = openPage();

    await fillIn(user, "Password", "12345");
    await user.click(screen.getByRole("button", { name: "Create account" }));

    expect(await screen.findByText("Enter your name.")).toBeVisible();
    expect(
        screen.getByText(
            "Enter the full email address, such as asha@example.com.",
        ),
    ).toBeVisible();
    expect(screen.getByText("Use at least 6 characters.")).toBeVisible();
    expect(screen.getByLabelText("Name")).toHaveFocus();
    expect(requests).toEqual([]);
});

test("the password rule shows when the password is long enough", async () => {
    const user = openPage();
    const rule = screen.getByText("At least 6 characters");

    await fillIn(user, "Password", "12345");
    expect(rule).not.toHaveClass("text-success");

    await user.type(screen.getByLabelText("Password"), "6");
    expect(rule).toHaveClass("text-success");
});

test("a second try while the first one is running sends nothing", async () => {
    const requests = fakeBackend("no answer yet");
    const user = openPage();

    await signUp(user);

    const button = screen.getByRole("button", { name: "Create account" });
    expect(button).toHaveAttribute("aria-busy", "true");

    await user.click(button);
    await user.type(screen.getByLabelText("Password"), "{Enter}");

    expect(requests).toHaveLength(1);
});

test("without a connection, the user sees why and keeps the text", async () => {
    fakeBackend("no connection");
    const user = openPage();

    await signUp(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Check your internet connection",
    );
    expect(screen.getByLabelText("Email")).toHaveValue("asha@example.com");
    expect(screen.getByLabelText("Password")).toHaveValue("blue river");
});

test("the user can ask for the email again after one minute", async () => {
    // Only the countdown needs a fake clock.
    vi.useFakeTimers({ toFake: ["setInterval", "clearInterval"] });
    const requests = fakeBackend({ status: 202 }, { status: 202 });
    const user = openPage();

    await signUp(user);

    expect(
        await screen.findByRole("button", { name: /^Send again in \d+ s$/ }),
    ).toBeDisabled();

    act(() => vi.advanceTimersByTime(60_000));
    await user.click(screen.getByRole("button", { name: "Send again" }));

    expect(await screen.findByRole("status")).toHaveTextContent(
        "we sent a new link",
    );
    expect(requests[1]).toEqual({
        path: "/auth/resend-verification",
        body: { email: "asha@example.com" },
    });
    expect(
        screen.getByRole("button", { name: /^Send again in \d+ s$/ }),
    ).toBeDisabled();
});

test("after a mistake in the email, the user can go back and keeps the rest", async () => {
    fakeBackend({ status: 202 });
    const user = openPage();

    await signUp(user);
    await user.click(
        await screen.findByRole("button", { name: "Use another email" }),
    );

    expect(screen.getByLabelText("Name")).toHaveValue(" Asha Rao ");
    expect(screen.getByLabelText("Email")).toHaveValue("asha@example.com");
});

test("a leaked password shows the message next to the password", async () => {
    fakeBackend({
        status: 400,
        body: { code: "LEAKED_PASSWORD", detail: "Choose another password." },
    });
    const user = openPage();

    await signUp(user);

    expect(await screen.findByText("Choose another password.")).toBeVisible();
    expect(screen.getByLabelText("Password")).toBeInvalid();
    expect(screen.getByLabelText("Password")).toHaveFocus();
});

test("an error of the backend about one input shows next to it", async () => {
    fakeBackend({
        status: 400,
        body: {
            code: "VALIDATION_FAILED",
            detail: "Some values are not valid.",
            errors: [{ field: "email", message: "is not valid" }],
        },
    });
    const user = openPage();

    await signUp(user);

    expect(await screen.findByText("Is not valid.")).toBeVisible();
    expect(screen.getByLabelText("Email")).toBeInvalid();
    expect(screen.getByLabelText("Email")).toHaveFocus();
});

test("too many tries show a message above the form", async () => {
    fakeBackend({
        status: 429,
        body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
    });
    const user = openPage();

    await signUp(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Too many tries.",
    );
});

test("a long wait shows in minutes on the button", async () => {
    vi.useFakeTimers({ toFake: ["setInterval", "clearInterval"] });
    fakeBackend(
        { status: 202 },
        {
            status: 429,
            body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
            headers: { "Retry-After": "1800" },
        },
    );
    const user = openPage();

    await signUp(user);
    await screen.findByRole("heading", { name: "Check your email" });
    act(() => vi.advanceTimersByTime(60_000));
    await user.click(screen.getByRole("button", { name: "Send again" }));

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Try again in 30 minutes.",
    );
    expect(
        screen.getByRole("button", { name: "Send again in 30 min" }),
    ).toBeDisabled();
});

test("a new user can also start with Google", () => {
    openPage();

    // The browser must leave our website, so this is a normal link.
    expect(
        screen.getByRole("link", { name: "Continue with Google" }),
    ).toHaveAttribute("href", "/api/v1/auth/google");
});
