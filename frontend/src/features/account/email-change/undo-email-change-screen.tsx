import { NewPasswordByLink } from "../new-password-by-link";

/** For the owner of the old email, when someone else changed the email of the account. */
export function UndoEmailChangeScreen() {
    return (
        <NewPasswordByLink
            address="/auth/undo-email-change"
            wallWords="Welcome back"
            form={{
                title: "Take your account back",
                text: "Choose a new password. Your old email comes back, and we log out everyone who is in your account.",
                button: "Take account back",
            }}
            success={{
                title: "Your account is yours again",
                text: "Your old email works again, and everyone else is logged out. Log in with it and your new password.",
            }}
            invalidLink={{
                text: "It works once, and only for 7 days after the change. If you already used it, log in with your old email and your new password.",
                nextPage: "/login",
                button: "Log in",
            }}
        />
    );
}
