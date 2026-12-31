import type { Metadata } from "next";
import { MessagePage } from "@/components/message";
import { StopFollowingScreen } from "@/features/collections/follow/stop-following-screen";

export const metadata: Metadata = {
    title: "Stop following",
    // Useful only with a link from an email.
    robots: { index: false },
};

export default function StopFollowingPage() {
    return (
        <MessagePage>
            <StopFollowingScreen />
        </MessagePage>
    );
}
