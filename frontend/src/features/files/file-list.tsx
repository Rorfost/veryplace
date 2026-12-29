import Link from "next/link";
import { ItemRow } from "@/components/item-row";
import { itemIcons } from "@/components/item-kinds";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { DownloadLink } from "@/components/ui/download-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { textLink } from "@/features/account/form-parts";
import { SeveralToCollection } from "@/features/collections/existing-things-dialog";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { toDayName } from "@/lib/day-name";
import { fileSize } from "@/lib/file-size";
import { contentAddress } from "./file-address";
import { type FileStorage, useFiles } from "./queries";
import { describeShare } from "./share/describe-share";

type FileListProps = {
    canDownload: boolean;
    /** Empty while it loads. */
    storage?: FileStorage;
};

/** Every file of the user, the newest first. */
export function FileList({ canDownload, storage }: FileListProps) {
    const files = useFiles();
    const items = files.data?.pages.flatMap((page) => page.items) ?? [];

    if (files.isPending) {
        return <LoadingIndicator>Loading your files…</LoadingIndicator>;
    }

    if (files.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load your files"
                message={files.error.message}
                loading={files.isFetching}
                onTryAgain={() => files.refetch()}
            />
        );
    }

    if (items.length === 0) {
        return (
            <NoItemsYet text="Keep your files here, get them back on every device, and share them with a link." />
        );
    }

    return (
        <>
            <SeveralToCollection kind="FILE" />
            <ul>
                {items.map(({ id, name, sizeBytes, createdAt, share }) => (
                    <ItemRow
                        key={id}
                        icon={itemIcons.file}
                        href={`/files/${id}`}
                        title={name}
                        details={describeShare(share)}
                        side={[
                            fileSize(sizeBytes),
                            toDayName(createdAt, files.dataUpdatedAt),
                        ]}
                        action={
                            canDownload && (
                                <DownloadLink
                                    href={contentAddress(id)}
                                    label={`Download ${name}`}
                                    hasOnlyIcon
                                    variant="ghost"
                                />
                            )
                        }
                    />
                ))}
            </ul>

            <ListEnd
                className="mt-4"
                query={files}
                shown={`${countOf(items.length, "file")} shown`}
                problem="We could not load the older files"
            >
                {storage && <UsedSpace storage={storage} />}
            </ListEnd>
        </>
    );
}

/** Such as "Your files use 340 MB of 1 GB. 20 MB of it are in the trash." */
function UsedSpace({ storage }: { storage: FileStorage }) {
    const { usedBytes, trashBytes, maxBytes } = storage;
    const limit = maxBytes === null ? "" : ` of ${fileSize(maxBytes)}`;

    return (
        <>
            Your files use {fileSize(usedBytes)}
            {limit}.
            {trashBytes > 0 && (
                <>
                    {" "}
                    {fileSize(trashBytes)} of it are in{" "}
                    <Link href="/trash" className={textLink}>
                        the trash
                    </Link>
                    .
                </>
            )}
        </>
    );
}
