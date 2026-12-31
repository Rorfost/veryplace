import type { Metadata } from "next";
import { DeveloperPages } from "@/features/developers/shell/developer-pages";
import { DeveloperShell } from "@/features/developers/shell/developer-shell";

export const metadata: Metadata = {
    title: {
        default: "Developer mode",
        template: "%s | VeryPlace developers",
    },
    robots: { index: false },
};

/** Waits until the server knows the user, like the admin area. */
export const instant = false;

/** Every page in this folder needs developer mode. */
export default function DeveloperLayout({
    children,
}: {
    children: React.ReactNode;
}) {
    return (
        <DeveloperPages>
            <DeveloperShell>{children}</DeveloperShell>
        </DeveloperPages>
    );
}
