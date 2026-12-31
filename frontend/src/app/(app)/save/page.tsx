import type { Metadata } from "next";
import { SaveScreen } from "@/features/save-from-anywhere/save-screen";

export const metadata: Metadata = {
    title: "Save",
};

export default function SavePage() {
    return <SaveScreen />;
}
