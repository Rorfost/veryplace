import type { Metadata } from "next";
import { SharedByMeScreen } from "@/features/access/shared-pages/shared-by-me-screen";

export const metadata: Metadata = {
    title: "Shared by me",
};

export default function SharedByMePage() {
    return <SharedByMeScreen />;
}
