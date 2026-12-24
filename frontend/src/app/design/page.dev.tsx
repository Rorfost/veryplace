import type { Metadata } from "next";
import { DesignReference } from "@/features/design-reference/design-reference";

export const metadata: Metadata = {
    title: "Design reference",
};

/**
 * Only for development. Next.js reads "page.dev.tsx" as a page only while "next dev" runs (see
 * next.config.ts), so a production build has no /design page and none of its code.
 */
export default function DesignPage() {
    return <DesignReference />;
}
