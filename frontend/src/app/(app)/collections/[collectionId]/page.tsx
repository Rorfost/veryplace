import type { Metadata } from "next";
import { CollectionScreen } from "@/features/collections/open-collection/collection-screen";

export const metadata: Metadata = {
    title: "Collection",
};

export default async function CollectionPage({
    params,
}: PageProps<"/collections/[collectionId]">) {
    const { collectionId } = await params;

    return <CollectionScreen key={collectionId} collectionId={collectionId} />;
}
