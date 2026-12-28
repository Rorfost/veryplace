import { toWords } from "./to-words";

/** The backend sends an email after each of these events. */
const emailNames: Partial<Record<string, string>> = {
    AccountBlocked: "The account is blocked",
    AccountUnblocked: "The account works again",
    AccountDeleted: "The account is deleted",
    AccountDeletedByUs: "We deleted the account",
    AccountRestoredByUs: "We restored the account",
    RestoreLinkRequested: "Link to restore the account",
    EmailChangeRequested: "Link for a new email address",
    EmailChanged: "The email address changed",
    EmailChangeUndone: "The old email address is back",
    GoogleLoginAdded: "New login with Google",
    PasswordChangedInSettings: "The password changed in the settings",
    PasswordResetRequested: "Link for a new password",
    PasswordChanged: "The password changed",
    SignUpRepeated: "Sign-up with an address that has an account",
    UsernameRemoved: "We took the username away",
    EmailVerificationRequested: "Link to confirm the email address",
    CaseDecided: "Decision about a link, for its owner",
    AnswerWanted: "Receipt for a report",
};

/** Such as "Link for a new password". */
export const emailNameOf = (kind: string) => emailNames[kind] ?? toWords(kind);
