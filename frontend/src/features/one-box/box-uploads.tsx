import { cn } from "cn";
import { FailedUploads } from "@/features/files/upload/failed-uploads";
import { readDropped } from "@/features/files/upload/read-dropped";
import { RunningUploads } from "@/features/files/upload/running-uploads";
import { useUploads } from "@/features/files/upload/uploads-provider";
import { useFileDrop } from "@/lib/use-file-drop";

/** Takes files that the user drops on the page, and shows what happens with them. */
export function BoxUploads({ collectionId }: { collectionId?: string }) {
    const { current, waiting, finished, failed, queue } = useUploads();
    const isOver = useFileDrop((data) =>
        queue.add(readDropped(data), collectionId),
    );

    return (
        <div
            className={cn(
                "flex flex-col gap-4",
                (isOver || current || failed.length > 0) && "mt-4",
            )}
        >
            {isOver && (
                <p className="rounded-xl border border-primary bg-soft p-5 text-lg font-medium text-soft-foreground">
                    {collectionId
                        ? "Drop them to put them into this collection"
                        : "Drop them to save them"}
                </p>
            )}

            {current && (
                <RunningUploads
                    {...current}
                    position={finished + 1}
                    total={finished + 1 + waiting.length}
                    onCancel={queue.cancel}
                />
            )}

            {failed.length > 0 && (
                <FailedUploads
                    uploads={failed}
                    onTryAgain={queue.tryAgain}
                    onClose={queue.forgetFailed}
                />
            )}
        </div>
    );
}
