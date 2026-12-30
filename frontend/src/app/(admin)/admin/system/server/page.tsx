import type { Metadata } from "next";
import { ServerScreen } from "@/features/admin/system/server-screen";

export const metadata: Metadata = {
    title: "Server",
};

export default function ServerPage() {
    return <ServerScreen />;
}
