import type { Metadata } from "next";
import { StartScreen } from "@/features/developers/start/start-screen";

export const metadata: Metadata = {
    title: "Start",
};

export default function Page() {
    return <StartScreen />;
}
