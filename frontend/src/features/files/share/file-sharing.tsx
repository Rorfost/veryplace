import { PageSection } from "@/components/page-section";
import { OpensSection } from "@/features/sharing/analytics/opens-section";
import { ShareBox } from "@/features/sharing/box/share-box";
import { withIds } from "@/lib/api-path";
import { fileKey, type SavedFile } from "../queries";
import { useFileSharing } from "./use-file-sharing";

/** The parts of the page of a file that are about its link. */
export function FileSharing({ file }: { file: SavedFile }) {
    const actions = useFileSharing(file.id);
    const { id: fileId, share } = file;

    return (
        <>
            <PageSection
                title="Share"
                help="Who can download this file, and how."
            >
                <ShareBox
                    kind="file"
                    share={share}
                    actions={actions}
                    qrCodePath={withIds("/files/{fileId}/qr-code", { fileId })}
                />
            </PageSection>

            {share && (
                <OpensSection
                    kind="file"
                    counted="download"
                    item={share}
                    itemKey={fileKey(fileId)}
                    path={withIds("/files/{fileId}/analytics", { fileId })}
                />
            )}
        </>
    );
}
