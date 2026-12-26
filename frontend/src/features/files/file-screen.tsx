"use client";

import { useRouter } from "next/navigation";
import { BackLink } from "@/components/back-link";
import { MainHeading } from "@/components/main-heading";
import { PageSection } from "@/components/page-section";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { DownloadLink } from "@/components/ui/download-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { toDayInSentence } from "@/lib/day-name";
import { fileSize } from "@/lib/file-size";
import { contentAddress } from "./file-address";
import { FilesOff } from "./files-off";
import { useDeleteFile } from "./mutations";
import { type SavedFile, useFile, useFileStorage } from "./queries";
import { RenameFileForm } from "./rename-file-form";
import { FileSharing } from "./share/file-sharing";

/** Everything about one file of the user. */
export function FileScreen({ fileId }: { fileId: string }) {
    const file = useFile(fileId);

    return (
        <>
            <BackLink href="/files">Files</BackLink>

            {file.isPending && (
                <LoadingIndicator>Loading your file…</LoadingIndicator>
            )}

            {file.isLoadingError && (
                <ItemProblem
                    kind="file"
                    error={file.error}
                    loading={file.isFetching}
                    onTryAgain={() => file.refetch()}
                    listHref="/files"
                />
            )}

            {file.data && (
                <FileDetails file={file.data} now={file.dataUpdatedAt} />
            )}
        </>
    );
}

type FileDetailsProps = {
    file: SavedFile;
    /** When the file arrived, in milliseconds. */
    now: number;
};

function FileDetails({ file, now }: FileDetailsProps) {
    const areFilesOff = useFileStorage().data?.enabled === false;

    return (
        <div className="flex flex-col gap-10">
            <div className="flex max-w-3xl flex-col gap-5">
                <div className="flex flex-col gap-2">
                    <MainHeading className="text-2xl wrap-anywhere md:text-3xl">
                        {file.name}
                    </MainHeading>

                    <p className="text-lg text-muted-foreground tabular-nums">
                        {fileSize(file.sizeBytes)}, added{" "}
                        {toDayInSentence(file.createdAt, now)}
                    </p>
                </div>

                {areFilesOff ? (
                    <FilesOff />
                ) : (
                    <DownloadLink
                        href={contentAddress(file.id)}
                        label="Download"
                        className="self-start"
                    />
                )}
            </div>

            <FileSharing file={file} />

            <PageSection
                title="Rename"
                help="The file gets this name when somebody downloads it."
            >
                <RenameFileForm file={file} />
            </PageSection>

            <DeleteSection fileId={file.id} isShared={file.share !== null} />
        </div>
    );
}

type DeleteSectionProps = { fileId: string; isShared: boolean };

function DeleteSection({ fileId, isShared }: DeleteSectionProps) {
    const router = useRouter();
    const remove = useDeleteFile(fileId);

    async function deleteFile() {
        await remove.mutateAsync();

        toast.add({ type: "success", title: "File deleted" });
        router.replace("/files");
    }

    return (
        <PageSection
            title="Delete"
            help="Nobody can open the file after that, also not you."
        >
            <ConfirmDialog
                trigger={
                    <Button variant="outline" className="text-error">
                        Delete file
                    </Button>
                }
                title="Delete this file?"
                description={`Nobody can open it anymore${isShared ? ", also not with its link" : ""}. If you still need it, download it first.`}
                confirmLabel="Delete file"
                destructive
                onConfirm={deleteFile}
                errorMessage="We could not delete this file. Please try again."
            />
        </PageSection>
    );
}
