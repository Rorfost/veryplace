import type { Metadata } from "next";
import { ConfirmEmailScreen } from "@/features/account/confirm-email/confirm-email-screen";

export const metadata: Metadata = {
    title: "Confirm your email",
    // Useful only with a link from an email.
    robots: { index: false },
};

export default function ConfirmEmailPage() {
    return <ConfirmEmailScreen />;
}
