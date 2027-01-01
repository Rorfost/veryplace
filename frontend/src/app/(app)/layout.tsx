import type { Metadata } from "next";
import { PrivateFrame } from "@/features/shell/private-frame";

export const metadata: Metadata = {
    // Search engines cannot open these pages.
    robots: { index: false },
};

/**
 * The first private page waits until the server knows the user, so nobody sees an empty or a wrong
 * page before. After that, the user moves between private pages without this wait.
 */
export const instant = false;

/** Every page in this folder needs a login and has the menu. */
export default function PrivateLayout({
    children,
}: {
    children: React.ReactNode;
}) {
    return <PrivateFrame>{children}</PrivateFrame>;
}
