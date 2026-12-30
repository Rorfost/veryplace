import type { Metadata } from "next";
import { SharedWithMeScreen } from "@/features/access/shared-pages/shared-with-me-screen";

export const metadata: Metadata = {
    title: "Shared with me",
};

export default function SharedPage() {
    return <SharedWithMeScreen />;
}
