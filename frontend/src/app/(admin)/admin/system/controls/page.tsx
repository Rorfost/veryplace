import type { Metadata } from "next";
import { ControlsScreen } from "@/features/admin/system/controls-screen";

export const metadata: Metadata = {
    title: "Controls",
};

export default function ControlsPage() {
    return <ControlsScreen />;
}
