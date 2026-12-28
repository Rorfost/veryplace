import { itemIcons } from "@/components/item-kinds";
import { fileSize } from "@/lib/file-size";

const FileIcon = itemIcons.file;

type FileFactsProps = { name: string; sizeBytes: number };

/** What the visitor gets, before the download and after it. */
export function FileFacts({ name, sizeBytes }: FileFactsProps) {
    return (
        <div className="flex w-full items-center gap-4 rounded-xl border bg-card p-5">
            <FileIcon
                aria-hidden="true"
                className="size-6 shrink-0 text-muted-foreground"
            />

            <div className="min-w-0">
                <p
                    dir="auto"
                    translate="no"
                    className="line-clamp-3 text-lg font-medium wrap-anywhere"
                >
                    {name}
                </p>
                <p className="text-muted-foreground tabular-nums">
                    {fileSize(sizeBytes)}
                </p>
            </div>
        </div>
    );
}
