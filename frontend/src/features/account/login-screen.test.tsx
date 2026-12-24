import { render, screen, waitFor } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { LoginScreen } from "./login-screen";

const push = vi.fn();

vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

beforeEach(() => push.mockReset());

function openPage(googleError?: React.ReactNode) {
    render(<LoginScreen googleError={googleError} />, {
        wrapper: QueryProvider,
    });

    return userEvent.setup();
}

async function logIn(user: UserEvent) {
    await fillIn(user, "Email", "asha@example.com");
    await fillIn(user, "Password", "blue river");
    await user.click(screen.getByRole("button", { name: "Log in" }));
}

const wrongLogin = {
    status: 400,
    body: { code: "WRONG_LOGIN", detail: "The email or password is wrong." },
};

const emailNotConfirmed = {
    status: 403,
    body: { code: "EMAIL_NOT_CONFIRMED", detail: "Confirm your email first." },
};

test("a right login opens the next page", async () => {
    const requests = fakeBackend({ status: 204 });
    const user = openPage();

    await user.click(
        screen.getByRole("checkbox", { name: "Keep me logged in for 30 days" }),
    );
    await logIn(user);

    await waitFor(() => expect(push).toHaveBeenCalledWith("/"));
    expect(requests).toEqual([
        {
            path: "/auth/login",
            body: {
                email: "asha@example.com",
                password: "blue river",
                keepLoggedIn: true,
            },
        },
    ]);
});

test("mistakes show at once, without a request", async () => {
    const requests = fakeBackend();
    const user = openPage();

    await user.type(screen.getByLabelText("Email"), "asha");
    await user.click(screen.getByRole("button", { name: "Log in" }));

    expect(
        await screen.findByText(
            "Enter the full email address, such as asha@example.com.",
        ),
    ).toBeVisible();
    expect(screen.getByText("Enter your password.")).toBeVisible();
    expect(screen.getByLabelText("Email")).toHaveFocus();
    expect(screen.getByLabelText("Email")).toBeInvalid();
    expect(requests).toEqual([]);
});

test("a wrong login shows the message until the user changes something", async () => {
    fakeBackend(wrongLogin);
    const user = openPage();

    await logIn(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "The email or password is wrong.",
    );
    expect(screen.getByLabelText("Password")).toHaveFocus();
    expect(push).not.toHaveBeenCalled();

    await user.type(screen.getByLabelText("Password"), "s");

    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
});

test("a user who has not confirmed the email can get a new link", async () => {
    const requests = fakeBackend(emailNotConfirmed, { status: 202 });
    const user = openPage();

    await logIn(user);
    await user.click(
        await screen.findByRole("button", { name: "Send a new link" }),
    );

    expect(
        await screen.findByRole("heading", { name: "Check your email" }),
    ).toHaveFocus();
    expect(screen.getByText("asha@example.com")).toBeVisible();
    expect(requests[1]).toEqual({
        path: "/auth/resend-verification",
        body: { email: "asha@example.com" },
    });
});

test("the message after a login with Google goes away with the next try", async () => {
    fakeBackend(wrongLogin);
    const user = openPage(<p>You stopped the login with Google.</p>);

    expect(
        screen.getByText("You stopped the login with Google."),
    ).toBeVisible();

    await logIn(user);

    await screen.findByRole("alert");
    expect(
        screen.queryByText("You stopped the login with Google."),
    ).not.toBeInTheDocument();
});

test("the choice to stay logged in also counts for Google", async () => {
    const user = openPage();
    const google = screen.getByRole("link", { name: "Continue with Google" });

    expect(google).toHaveAttribute("href", "/api/v1/auth/google");

    await user.click(
        screen.getByRole("checkbox", { name: "Keep me logged in for 30 days" }),
    );

    expect(google).toHaveAttribute(
        "href",
        "/api/v1/auth/google?keepLoggedIn=true",
    );
});
