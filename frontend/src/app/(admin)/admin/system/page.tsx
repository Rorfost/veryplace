import type { Metadata } from "next";
import { JobsScreen } from "@/features/admin/system/jobs-screen";

export const metadata: Metadata = {
    title: "Background jobs",
};

export default function JobsPage() {
    return <JobsScreen />;
}
