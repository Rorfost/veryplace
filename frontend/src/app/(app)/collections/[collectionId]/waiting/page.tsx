import type { Metadata } from "next";
import { WaitingScreen } from "@/features/collections/collecting/waiting-screen";

export const metadata: Metadata = {
    title: "Waiting for you",
};

export default async function WaitingPage({
    params,
}: PageProps<"/collections/[collectionId]/waiting">) {
    const { collectionId } = await params;

    return <WaitingScreen key={collectionId} collectionId={collectionId} />;
}
