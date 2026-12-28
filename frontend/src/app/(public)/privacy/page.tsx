import type { Metadata } from "next";
import { PrivacyPolicy } from "@/features/legal/privacy-policy";

export const metadata: Metadata = {
    title: "Privacy policy",
    description:
        "What VeryPlace saves about you, how long we keep it, who can see it, and what you can do.",
};

export default function Page() {
    return <PrivacyPolicy />;
}
