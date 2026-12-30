import type { Metadata } from "next";
import { BannedScreen } from "@/features/admin/users/banned-screen";

export const metadata: Metadata = {
    title: "Banned names",
};

export default function BannedPage() {
    return <BannedScreen />;
}
