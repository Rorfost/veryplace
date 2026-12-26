import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { TextScreen } from "@/features/sharing/texts/text-screen";

export const metadata: Metadata = {
    title: "Text",
};

export default async function TextPage({
    params,
}: PageProps<"/texts/[textId]">) {
    const { textId } = await params;

    return (
        <FreshVisit>
            <TextScreen textId={textId} />
        </FreshVisit>
    );
}
