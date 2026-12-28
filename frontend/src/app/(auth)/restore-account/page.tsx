import type { Metadata } from "next";
import { RestoreAccountScreen } from "@/features/account/deletion/restore-account-screen";

export const metadata: Metadata = {
    title: "Restore your account",
    // Useful only with a link from an email.
    robots: { index: false },
};

export default function RestoreAccountPage() {
    return <RestoreAccountScreen />;
}
