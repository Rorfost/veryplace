import type { Metadata } from "next";
import { SecretsScreen } from "@/features/sharing/secrets/secrets-screen";

export const metadata: Metadata = {
    title: "Secrets",
};

export default function SecretsPage() {
    return <SecretsScreen />;
}
