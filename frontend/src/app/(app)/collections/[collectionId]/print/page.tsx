import type { Metadata } from "next";
import { OwnerPrintScreen } from "@/features/collections/print/owner-print-screen";

export const metadata: Metadata = {
    title: "Print or save as PDF",
};

export default async function PrintPage({
    params,
}: PageProps<"/collections/[collectionId]/print">) {
    const { collectionId } = await params;

    return <OwnerPrintScreen key={collectionId} collectionId={collectionId} />;
}
