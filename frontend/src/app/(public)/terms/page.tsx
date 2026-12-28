import type { Metadata } from "next";
import { Terms } from "@/features/legal/terms";

export const metadata: Metadata = {
    title: "Terms",
    description:
        "The rules for using VeryPlace: what you can do, what is not allowed, and what you can expect from us.",
};

export default function Page() {
    return <Terms />;
}
