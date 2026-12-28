import type { Metadata } from "next";
import { TextsScreen } from "@/features/sharing/texts/texts-screen";

export const metadata: Metadata = {
    title: "Texts",
};

export default function TextsPage() {
    return <TextsScreen />;
}
