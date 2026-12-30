import type { Metadata } from "next";
import { JoinScreen } from "@/features/access/join/join-screen";

export const metadata: Metadata = {
    title: "Edit",
};

/** Only a step between a shared page and the thing itself. */
export default function JoinPage() {
    return <JoinScreen />;
}
