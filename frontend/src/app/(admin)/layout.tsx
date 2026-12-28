import type { Metadata } from "next";
import { AdminPages } from "@/features/admin/access/admin-pages";
import { AdminShell } from "@/features/admin/shell/admin-shell";

export const metadata: Metadata = {
    title: {
        default: "Admin",
        template: "%s | VeryPlace admin",
    },
    robots: { index: false },
};

/** Waits until the server knows the user, so nobody else sees anything of these pages. */
export const instant = false;

/** Every page in this folder is only for the admin, and has the menu of the admin area. */
export default function AdminLayout({
    children,
}: {
    children: React.ReactNode;
}) {
    return (
        <AdminPages>
            <AdminShell>{children}</AdminShell>
        </AdminPages>
    );
}
