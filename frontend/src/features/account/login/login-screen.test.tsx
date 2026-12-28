import { render, screen, waitFor } from "@testing-library/react";
import userEvent, { type UserEvent } from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { openFreshPage, reloadPage } from "@/lib/fresh-page";
import { fakeBackend } from "@/test/fake-backend";
import { fillIn } from "@/test/fill-in";
import { LoginScreen } from "./login-screen";

vi.mock("@/lib/fresh-page");

beforeEach(() => void vi.mocked(openFreshPage).mockReset());

function openPage(props?: React.ComponentProps<typeof LoginScreen>) {
    render(<LoginScreen {...props} />, { wrapper: QueryProvider });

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

test("a right login opens the start page", async () => {
    const requests = fakeBackend({ status: 204 });
    const user = openPage();

    await user.click(
        screen.getByRole("checkbox", { name: "Keep me logged in for 30 days" }),
    );
    await logIn(user);

    await waitFor(() =>
        expect(openFreshPage).toHaveBeenCalledWith("/dashboard"),
    );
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

test("after the login, the page opens that the user wanted at first", async () => {
    fakeBackend({ status: 204 });
    const user = openPage({ nextPage: Promise.resolve("/notes?tag=a") });

    await waitFor(() =>
        expect(
            screen.getByRole("link", { name: "Continue with Google" }),
        ).toHaveAttribute(
            "href",
            "/api/v1/auth/google?next=%2Fnotes%3Ftag%3Da",
        ),
    );

    await logIn(user);

    await waitFor(() =>
        expect(openFreshPage).toHaveBeenCalledWith("/notes?tag=a"),
    );
});

test("the Back button does not show the end of an old login again", async () => {
    fakeBackend({ status: 204 });
    const user = openPage();

    await logIn(user);
    await waitFor(() => expect(openFreshPage).toHaveBeenCalled());

    window.dispatchEvent(
        Object.assign(new Event("pageshow"), { persisted: true }),
    );

    expect(reloadPage).toHaveBeenCalledOnce();
});

test("the code of a link in an email stays for the page after the login", async () => {
    window.history.replaceState(null, "", "/login#token=code-1");
    fakeBackend({ status: 204 });
    const user = openPage({ nextPage: Promise.resolve("/confirm-new-email") });

    await logIn(user);

    await waitFor(() =>
        expect(openFreshPage).toHaveBeenCalledWith(
            "/confirm-new-email#token=code-1",
        ),
    );
    window.history.replaceState(null, "", "/");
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
    expect(openFreshPage).not.toHaveBeenCalled();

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
    const user = openPage({
        googleError: <p>You stopped the login with Google.</p>,
    });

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

test("a second try while the first one is running sends nothing", async () => {
    const requests = fakeBackend("no answer yet");
    const user = openPage();

    await logIn(user);

    const button = screen.getByRole("button", { name: "Log in" });
    expect(button).toHaveAttribute("aria-busy", "true");

    await user.click(button);
    await user.type(screen.getByLabelText("Password"), "{Enter}");

    expect(requests).toHaveLength(1);
});

test("after too many tries, the user sees how long to wait", async () => {
    fakeBackend({
        status: 429,
        body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
        headers: { "Retry-After": "840" },
    });
    const user = openPage();

    await logIn(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Too many tries. Try again in 14 minutes.",
    );
    expect(openFreshPage).not.toHaveBeenCalled();
});

test("without a connection, the user sees why and keeps the text", async () => {
    fakeBackend("no connection");
    const user = openPage();

    await logIn(user);

    expect(await screen.findByRole("alert")).toHaveTextContent(
        "Check your internet connection",
    );
    expect(screen.getByLabelText("Email")).toHaveValue("asha@example.com");
    expect(screen.getByLabelText("Password")).toHaveValue("blue river");
});

test("when a new link is not possible yet, the message says when", async () => {
    fakeBackend(emailNotConfirmed, {
        status: 429,
        body: { code: "TOO_MANY_REQUESTS", detail: "Too many tries." },
        headers: { "Retry-After": "120" },
    });
    const user = openPage();

    await logIn(user);
    await user.click(
        await screen.findByRole("button", { name: "Send a new link" }),
    );

    expect(
        await screen.findByText("Too many tries. Try again in 2 minutes."),
    ).toBeVisible();
    expect(screen.getByRole("heading", { name: "Log in" })).toBeVisible();
});
