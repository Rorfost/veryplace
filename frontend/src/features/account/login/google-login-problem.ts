import type { components } from "@/lib/api-types";

export type GoogleLoginProblem = components["schemas"]["GoogleLoginProblem"];

/** After a login with Google that did not work, the backend opens "/login?error=..." with one of these. */
const messages: Record<GoogleLoginProblem, string> = {
    GOOGLE_LOGIN_OFF:
        "Login with Google is not available right now. Use your email and password.",
    GOOGLE_LOGIN_CANCELLED:
        "You stopped the login with Google. Try again, or use your email and password.",
    GOOGLE_LOGIN_FAILED:
        "The login with Google did not work. Try again in a moment.",
    GOOGLE_EMAIL_NOT_VERIFIED:
        "Google has not confirmed the email of this account yet. Confirm it at Google first, or sign up with your email.",
    SIGN_UP_OFF:
        "New accounts are turned off for a short time. Try again later. If you already have an account, log in with it.",
    PASSWORD_LOGIN_NEEDED:
        "There is already an account with this email. Log in with your password.",
    OTHER_GOOGLE_ACCOUNT:
        "The account with this email uses another Google account. Choose that one, or log in with your password.",
    ACCOUNT_DELETED:
        "This account was deleted, but you can still restore it. Open the link that we sent to your email.",
    ACCOUNT_BLOCKED:
        "This account is blocked. The reason is in the email that we sent you.",
    TOO_MANY_REQUESTS: "Too many tries. Wait a few minutes and try again.",
};

/** Returns nothing for a text that is not from our backend, because anyone can change the address. */
export function googleLoginMessage(code: string | undefined) {
    return code !== undefined && Object.hasOwn(messages, code)
        ? messages[code as GoogleLoginProblem]
        : undefined;
}
