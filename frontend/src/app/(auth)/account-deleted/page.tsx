import type { Metadata } from "next";
import { AccountDeletedScreen } from "@/features/account/deletion/account-deleted-screen";

export const metadata: Metadata = {
    title: "Your account is deleted",
    // Useful only right after the deletion.
    robots: { index: false },
};

export default function AccountDeletedPage() {
    return <AccountDeletedScreen />;
}
