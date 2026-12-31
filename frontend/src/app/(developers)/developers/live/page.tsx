import type { Metadata } from "next";
import { LiveScreen } from "@/features/developers/live/live-screen";

export const metadata: Metadata = {
    title: "Live",
};

export default function Page() {
    return <LiveScreen />;
}
