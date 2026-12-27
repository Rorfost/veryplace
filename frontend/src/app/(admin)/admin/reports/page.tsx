import type { Metadata } from "next";
import { ReportsScreen } from "@/features/admin/reports/reports-screen";

export const metadata: Metadata = {
    title: "Reports",
};

export default function ReportsPage() {
    return <ReportsScreen />;
}
