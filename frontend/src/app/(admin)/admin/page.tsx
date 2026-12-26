import type { Metadata } from "next";
import { OverviewScreen } from "@/features/admin/overview/overview-screen";

export const metadata: Metadata = {
    title: "Overview",
};

export default function AdminPage() {
    return <OverviewScreen />;
}
