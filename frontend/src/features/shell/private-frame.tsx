import { PrivatePages } from "@/features/account/session/private-pages";
import { UploadsProvider } from "@/features/files/upload/uploads-provider";
import { AppShell } from "./app-shell";

/** Around a page for somebody who is logged in: the login, the uploads and the menu. */
export function PrivateFrame({ children }: { children: React.ReactNode }) {
    return (
        <PrivatePages>
            <UploadsProvider>
                <AppShell>{children}</AppShell>
            </UploadsProvider>
        </PrivatePages>
    );
}
