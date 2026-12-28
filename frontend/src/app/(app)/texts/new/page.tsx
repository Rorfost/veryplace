import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { NewTextScreen } from "@/features/sharing/texts/new-text-screen";

export const metadata: Metadata = {
    title: "New text",
};

export default function NewTextPage() {
    return (
        <FreshVisit>
            <NewTextScreen />
        </FreshVisit>
    );
}
