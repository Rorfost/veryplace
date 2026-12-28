import type { Metadata } from "next";
import { SecurityActivityScreen } from "@/features/account/security-activity/security-activity-screen";

export const metadata: Metadata = {
    title: "Security activity",
};

export default function SecurityActivityPage() {
    return <SecurityActivityScreen />;
}
