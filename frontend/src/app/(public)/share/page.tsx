import type { Metadata } from "next";
import { GuestShareScreen } from "@/features/sharing/guests/guest-share-screen";
import { isGuestSharingOn } from "@/features/sharing/guests/guest-sharing-state";

export const metadata: Metadata = {
    title: "Share something now",
    description:
        "Make a short link or share a text. You need no account, and it works for 30 days.",
};

export default async function Page() {
    return <GuestShareScreen isOn={await isGuestSharingOn()} />;
}
