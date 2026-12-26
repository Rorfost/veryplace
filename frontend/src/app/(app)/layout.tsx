import type { Metadata } from "next";
import { PrivatePages } from "@/features/account/session/private-pages";
import { UploadsProvider } from "@/features/files/upload/uploads-provider";
import { AppShell } from "@/features/shell/app-shell";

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
    return (
        <PrivatePages>
            <UploadsProvider>
                <AppShell>{children}</AppShell>
            </UploadsProvider>
        </PrivatePages>
    );
}
