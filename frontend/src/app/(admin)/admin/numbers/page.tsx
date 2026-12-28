import type { Metadata } from "next";
import { NumbersScreen } from "@/features/admin/numbers/numbers-screen";

export const metadata: Metadata = {
    title: "Numbers over time",
};

export default function NumbersPage() {
    return <NumbersScreen />;
}
