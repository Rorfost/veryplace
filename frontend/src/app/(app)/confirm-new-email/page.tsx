import type { Metadata } from "next";
import { ConfirmNewEmailScreen } from "@/features/account/email-change/confirm-new-email-screen";

export const metadata: Metadata = {
    title: "Confirm your new email",
};

export default function ConfirmNewEmailPage() {
    return <ConfirmNewEmailScreen />;
}
