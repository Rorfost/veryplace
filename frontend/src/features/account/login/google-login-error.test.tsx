import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { GoogleLoginError } from "./google-login-error";

/** Opens the login page with this value for "error" in the address. */
async function openLogin(error?: string | string[]) {
    const searchParams = Promise.resolve({ error });

    render(await GoogleLoginError({ searchParams }));
}

test("the login page says why the login with Google did not work", async () => {
    await openLogin("GOOGLE_LOGIN_CANCELLED");

    expect(screen.getByRole("alert")).toHaveTextContent(
        "You stopped the login with Google. Try again, or use your email and password.",
    );
});

test.each([
    ["no error", undefined],
    ["an empty error", ""],
    ["a text from someone else", "Your account is blocked"],
    ["a name that every object has", "toString"],
    ["another name that every object has", "__proto__"],
    ["two errors", ["GOOGLE_LOGIN_FAILED", "GOOGLE_LOGIN_OFF"]],
])("the login page shows no message for %s", async (_name, error) => {
    await openLogin(error);

    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
});
