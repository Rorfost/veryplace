import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { LinksScreen } from "@/features/sharing/links/links-screen";

export const metadata: Metadata = {
    title: "Links",
};

export default function LinksPage() {
    return (
        <FreshVisit>
            <LinksScreen />
        </FreshVisit>
    );
}
