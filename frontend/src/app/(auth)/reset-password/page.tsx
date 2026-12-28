import type { Metadata } from "next";
import { ResetPasswordScreen } from "@/features/account/password-reset/reset-password-screen";

export const metadata: Metadata = {
    title: "Choose a new password",
    // Useful only with a link from an email.
    robots: { index: false },
};

export default function ResetPasswordPage() {
    return <ResetPasswordScreen />;
}
