import type { Metadata } from "next";
import { getLoginState } from "@/features/account/session/login-state";
import { PrivateFrame } from "@/features/shell/private-frame";
import { VisitorFrame } from "@/features/shell/visitor-frame";

export const metadata: Metadata = {
    // People share these pages with people, and not with search engines.
    robots: { index: false },
};

/** The page waits until the server knows if this is a user or a visitor. */
export const instant = false;

/** Everybody can open the pages in this folder. A user has the menu around them, like everywhere else. */
export default async function OpenLayout({
    children,
}: {
    children: React.ReactNode;
}) {
    const { status } = await getLoginState();
    const Frame = status === "logged in" ? PrivateFrame : VisitorFrame;

    return <Frame>{children}</Frame>;
}
