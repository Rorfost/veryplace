import type { Metadata } from "next";
import { AdminPages } from "@/features/admin/access/admin-pages";

export const metadata: Metadata = {
    title: "Admin",
    robots: { index: false },
};

/** Waits until the server knows the user, so nobody else sees anything of these pages. */
export const instant = false;

/** Every page in this folder is only for the admin. */
export default function AdminLayout({
    children,
}: {
    children: React.ReactNode;
}) {
    return <AdminPages>{children}</AdminPages>;
}
