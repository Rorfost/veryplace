import { NewPasswordByLink } from "../new-password-by-link";

export function ResetPasswordScreen() {
    return (
        <NewPasswordByLink
            address="/auth/reset-password"
            wallWords="Fresh start"
            form={{
                title: "Choose a new password",
                text: "We will log you out on all devices.",
                button: "Save password",
            }}
            success={{
                title: "Your password is changed",
                text: "We logged you out on all devices. Log in with your new password.",
            }}
            invalidLink={{
                text: "A link works once, and only for 1 hour.",
                nextPage: "/forgot-password",
                button: "Ask for a new link",
            }}
        />
    );
}
