import type { Metadata } from "next";
import { ApiScreen } from "@/features/developers/api/api-screen";

export const metadata: Metadata = {
    title: "API",
};

export default function Page() {
    return <ApiScreen />;
}
