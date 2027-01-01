import type { Metadata } from "next";
import { getLoginState } from "@/features/account/session/login-state";
import { DiscoverScreen } from "@/features/community/discover/discover-screen";

export const metadata: Metadata = {
    title: "Discover",
    description: "Collections that people on VeryPlace share with everybody.",
};

export default async function DiscoverPage() {
    const { status } = await getLoginState();

    return <DiscoverScreen isLoggedIn={status === "logged in"} />;
}
