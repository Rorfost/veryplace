import type { Metadata } from "next";
import { DesignReference } from "@/features/design-reference/design-reference";

export const metadata: Metadata = {
    title: "Design",
};

export default function Page() {
    return <DesignReference />;
}
