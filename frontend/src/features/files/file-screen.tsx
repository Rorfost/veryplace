"use client";

import { useRouter } from "next/navigation";
import { MainHeading } from "@/components/main-heading";
import { PageSection } from "@/components/page-section";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { DownloadLink } from "@/components/ui/download-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { isMine } from "@/features/access/own-thing";
import { SharedBy } from "@/features/access/shared-by";
import { ThingCollections } from "@/features/collections/add-to-collection-button";
import { BackToList } from "@/features/collections/back-to-collection";
import { toast } from "@/components/ui/toast";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { toDayInSentence } from "@/lib/day-name";
import { fileSize } from "@/lib/file-size";
import { contentAddress } from "./file-address";
import { FilesOff } from "./files-off";
import { useDeleteFile, useRestoreFile } from "./mutations";
import { type SavedFile, useFile, useFileStorage } from "./queries";
import { RenameFileForm } from "./rename-file-form";
import { FileSharing } from "./share/file-sharing";

/** Everything about one file of the user. */
export function FileScreen({ fileId }: { fileId: string }) {
    const file = useFile(fileId);

    return (
        <>
            <BackToList
                href="/files"
                isFromOthers={file.data && !isMine(file.data.access)}
            >
                Files
            </BackToList>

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
    const isOwner = isMine(file.access);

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

                {isOwner ? (
                    <ThingCollections
                        thing={{ kind: "FILE", id: file.id }}
                        className="-ml-2.5 self-start"
                    />
                ) : (
                    <SharedBy
                        access={file.access}
                        thing={{
                            kind: "FILE",
                            itemId: file.id,
                            name: file.name,
                        }}
                    />
                )}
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

            {isOwner && <OwnerSections file={file} />}
        </div>
    );
}

/** Only the owner can share, rename and delete the file. */
function OwnerSections({ file }: { file: SavedFile }) {
    return (
        <>
            <FileSharing file={file} />

            <PageSection
                title="Rename"
                help="The file gets this name when somebody downloads it."
            >
                <RenameFileForm file={file} />
            </PageSection>

            <DeleteSection fileId={file.id} isShared={file.share !== null} />
        </>
    );
}

type DeleteSectionProps = { fileId: string; isShared: boolean };

function DeleteSection({ fileId, isShared }: DeleteSectionProps) {
    const router = useRouter();
    const remove = useDeleteFile(fileId);
    const restore = useRestoreFile(fileId);

    async function deleteFile() {
        try {
            await remove.mutateAsync();
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        router.replace("/files");
        toast.add({
            type: "success",
            title: "File deleted",
            actionProps: {
                children: "Undo",
                onClick: () => restore.mutateAsync().catch(showProblem),
            },
        });
    }

    return (
        <PageSection
            title="Delete"
            help={`The file stays in the trash for 30 days, so you can bring it back.${isShared ? " Until then, its link does not work." : ""}`}
        >
            <Button
                variant="outline"
                className="text-error"
                loading={remove.isPending}
                onClick={deleteFile}
            >
                Delete file
            </Button>
        </PageSection>
    );
}
