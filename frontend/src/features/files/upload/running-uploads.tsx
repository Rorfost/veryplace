import { Button } from "@/components/ui/button";
import { Progress } from "@/components/ui/progress";
import { fileSize } from "@/lib/file-size";

type RunningUploadsProps = {
    file: File;
    /** How much of this file is sent, from 0 to 100. */
    percent: number;
    /** This is file 2 of 5. */
    position: number;
    total: number;
    onCancel: () => void;
};

/** The file on its way, and how many come after it. */
export function RunningUploads({
    file,
    percent,
    position,
    total,
    onCancel,
}: RunningUploadsProps) {
    // Our server has everything, and now gives it to the storage. Nobody can know how long this takes.
    const isSaving = percent >= 100;
    const isLast = position === total;

    return (
        <div className="flex flex-col gap-3 border-t pt-5 motion-safe:animate-appear">
            <div className="flex min-h-control items-center justify-between gap-4">
                <p role="status" className="text-muted-foreground tabular-nums">
                    {total === 1
                        ? "Uploading 1 file"
                        : `Uploading file ${position} of ${total}`}
                </p>

                {!(isSaving && isLast) && (
                    <Button
                        variant="ghost"
                        onClick={onCancel}
                        className="-mr-4"
                    >
                        {isLast ? "Cancel" : "Cancel all"}
                    </Button>
                )}
            </div>

            <Progress
                label={file.name}
                value={isSaving ? null : percent}
                detail={
                    isSaving
                        ? "Saving…"
                        : `${fileSize((file.size * percent) / 100)} of ${fileSize(file.size)}`
                }
            />
        </div>
    );
}
