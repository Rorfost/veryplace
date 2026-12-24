import { expect, test } from "vitest";
import { googleLoginMessage } from "./google-login-problem";

test("a problem from our backend gets a text", () => {
    expect(googleLoginMessage("PASSWORD_LOGIN_NEEDED")).toBe(
        "There is already an account with this email. Log in with your password.",
    );
});

test.each([undefined, "", "Call +1 555 to get help", "toString", "__proto__"])(
    "%s from the address shows nothing",
    (code) => {
        expect(googleLoginMessage(code)).toBeUndefined();
    },
);
