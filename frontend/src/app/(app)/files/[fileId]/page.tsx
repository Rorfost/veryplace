import type { Metadata } from "next";
import { FreshVisit } from "@/components/fresh-visit";
import { FileScreen } from "@/features/files/file-screen";

export const metadata: Metadata = {
    title: "File",
};

export default async function FilePage({
    params,
}: PageProps<"/files/[fileId]">) {
    const { fileId } = await params;

    return (
        <FreshVisit>
            <FileScreen fileId={fileId} />
        </FreshVisit>
    );
}
