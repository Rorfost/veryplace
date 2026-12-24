import { render, screen } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { expect, test } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { SignUpScreen } from "./sign-up-screen";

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

test("the user must wait before the email is sent again", async () => {
    fakeBackend({ status: 202 });
    const user = openPage();

    await signUp(user);

    expect(
        await screen.findByRole("button", { name: /^Send again in \d+ s$/ }),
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
