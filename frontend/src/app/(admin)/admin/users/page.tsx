import type { Metadata } from "next";
import { UsersScreen } from "@/features/admin/users/users-screen";

export const metadata: Metadata = {
    title: "Users",
};

export default function UsersPage() {
    return <UsersScreen />;
}
