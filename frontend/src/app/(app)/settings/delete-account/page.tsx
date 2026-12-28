import type { Metadata } from "next";
import { DeleteAccountScreen } from "@/features/account/deletion/delete-account-screen";

export const metadata: Metadata = {
    title: "Delete your account",
};

export default function DeleteAccountPage() {
    return <DeleteAccountScreen />;
}
