import type { Metadata } from "next";
import { TrashScreen } from "@/features/trash/trash-screen";

export const metadata: Metadata = {
    title: "Trash",
};

export default function TrashPage() {
    return <TrashScreen />;
}
