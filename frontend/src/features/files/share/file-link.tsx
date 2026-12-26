import { PageSection } from "@/components/page-section";
import { CopyButton } from "@/components/ui/copy-button";
import { toast } from "@/components/ui/toast";
import { OpensSection } from "@/features/sharing/analytics/opens-section";
import { ItemNotice } from "@/features/sharing/owner/item-notice";
import { StopSection } from "@/features/sharing/owner/stop-section";
import { QrCodeButton } from "@/features/sharing/qr-code/qr-code-button";
import { withIds } from "@/lib/api-path";
import { withoutScheme } from "@/lib/short-address";
import { fileKey, type FileShare } from "../queries";
import { EditShareForm } from "./edit-share-form";
import { useStopSharing, useUpdateFileShare } from "./mutations";

type FileLinkProps = {
    fileId: string;
    share: FileShare;
    /** Right after the user made the link, because almost everyone copies it next. */
    takesFocus: boolean;
    onStop: () => void;
};

/** The parts of the page of a file that are about its link. */
export function FileLink({ fileId, share, takesFocus, onStop }: FileLinkProps) {
    const update = useUpdateFileShare(fileId);
    const stop = useStopSharing(fileId);
    const isBlocked = share.status === "BLOCKED";

    async function deleteLink() {
        onStop();
        await stop.mutateAsync();

        toast.add({ type: "success", title: "Link deleted" });
    }

    return (
        <>
            <PageSection
                title="Link"
                help={
                    share.hasPassword
                        ? "People need this link and the password to download the file."
                        : "Everyone who has this link can download the file, without an account."
                }
            >
                <div className="flex flex-col gap-5">
                    <ItemNotice item={share} kind="link" counted="download" />

                    <p className="font-display text-xl font-bold tracking-tight wrap-anywhere">
                        {withoutScheme(share.url)}
                    </p>

                    {!isBlocked && (
                        <div className="flex flex-wrap gap-3">
                            <CopyButton
                                text={share.url}
                                label="Copy link"
                                autoFocus={takesFocus}
                            />
                            <QrCodeButton
                                kind="link"
                                path={withIds("/files/{fileId}/qr-code", {
                                    fileId,
                                })}
                                url={share.url}
                            />
                        </div>
                    )}
                </div>
            </PageSection>

            <OpensSection
                kind="file"
                counted="download"
                item={share}
                itemKey={fileKey(fileId)}
                path={withIds("/files/{fileId}/analytics", { fileId })}
            />

            {!isBlocked && (
                <>
                    <PageSection
                        title="Options"
                        help="Change who can download the file. The link stays the same, except when you change its name."
                    >
                        <EditShareForm fileId={fileId} share={share} />
                    </PageSection>

                    <StopSection
                        kind="link"
                        title="Turn off or delete the link"
                        whatStays="Your file stays."
                        isTurnedOff={share.status === "TURNED_OFF"}
                        turnOff={(turnedOff) =>
                            update.mutateAsync({ turnedOff })
                        }
                        deleteItem={deleteLink}
                    />
                </>
            )}
        </>
    );
}
