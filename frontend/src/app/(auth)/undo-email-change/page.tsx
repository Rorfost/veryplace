import type { Metadata } from "next";
import { UndoEmailChangeScreen } from "@/features/account/email-change/undo-email-change-screen";

export const metadata: Metadata = {
    title: "Take your account back",
    // Useful only with a link from an email.
    robots: { index: false },
};

export default function UndoEmailChangePage() {
    return <UndoEmailChangeScreen />;
}
