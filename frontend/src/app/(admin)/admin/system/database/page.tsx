import type { Metadata } from "next";
import { DatabaseScreen } from "@/features/admin/system/database-screen";

export const metadata: Metadata = {
    title: "Database",
};

export default function DatabasePage() {
    return <DatabaseScreen />;
}
