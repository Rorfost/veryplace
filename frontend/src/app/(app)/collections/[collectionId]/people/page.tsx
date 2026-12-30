import type { Metadata } from "next";
import { OwnerScreen } from "@/features/collections/owner-page/owner-screen";

export const metadata: Metadata = {
    title: "People and history",
};

export default async function OwnerPage({
    params,
}: PageProps<"/collections/[collectionId]/people">) {
    const { collectionId } = await params;

    return <OwnerScreen key={collectionId} collectionId={collectionId} />;
}
