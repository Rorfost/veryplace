import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { LinkScreen } from "@/features/sharing/links/link-screen";

export const metadata: Metadata = {
    title: "Link",
};

export default async function LinkPage({
    params,
}: PageProps<"/links/[linkId]">) {
    const { linkId } = await params;

    return (
        <FreshVisit>
            <LinkScreen linkId={linkId} />
        </FreshVisit>
    );
}
