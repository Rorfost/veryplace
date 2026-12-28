import { useRef } from "react";
import { cn } from "cn";
import { UploadIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useFileDrop } from "@/lib/use-file-drop";
import { findProblem } from "./check-file";
import { FailedUploads } from "./failed-uploads";
import { readDropped } from "./read-dropped";
import { RunningUploads } from "./running-uploads";
import { useUploads } from "./uploads-provider";

/** Takes new files, and shows what happens with them. */
export function UploadCard() {
    const { current, waiting, finished, failed, queue } = useUploads();
    const input = useRef<HTMLInputElement>(null);
    const chooseButton = useRef<HTMLButtonElement>(null);
    const isOver = useFileDrop((data) => queue.add(readDropped(data)));

    function addChosen({ target }: React.ChangeEvent<HTMLInputElement>) {
        queue.add(
            [...(target.files ?? [])].map((file) => ({
                file,
                problem: findProblem(file),
            })),
        );

        // Otherwise the browser says nothing when the user chooses the same file again.
        target.value = "";
    }

    /** The button that the user pressed goes away, so the focus needs a new place. */
    function andFocusOnChoose(action: () => void) {
        return () => {
            action();
            chooseButton.current?.focus();
        };
    }

    return (
        <div
            className={cn(
                "flex flex-col gap-6 rounded-xl border bg-card p-5 transition-colors duration-150 motion-reduce:transition-none sm:p-6",
                isOver && "border-primary bg-soft",
            )}
        >
            <div className="flex flex-col items-start gap-5 @xl:flex-row @xl:items-center @xl:justify-between">
                <div className="flex flex-col gap-1">
                    <p className="text-lg font-medium">
                        {isOver ? (
                            "Drop them to upload"
                        ) : (
                            <>
                                {/* Nobody can drag a file with a finger. */}
                                <span className="pointer-coarse:hidden">
                                    Drop files anywhere on this page
                                </span>
                                <span className="hidden pointer-coarse:inline">
                                    Add files from this device
                                </span>
                            </>
                        )}
                    </p>
                    <p className="text-pretty text-muted-foreground">
                        Up to 20 MB for each file. Only you can see them until
                        you share them.
                    </p>
                </div>

                <input
                    ref={input}
                    type="file"
                    multiple
                    hidden
                    aria-label="Files to upload"
                    onChange={addChosen}
                />
                <Button
                    ref={chooseButton}
                    onClick={() => input.current?.click()}
                >
                    <UploadIcon aria-hidden="true" />
                    Choose files
                </Button>
            </div>

            {current && (
                <RunningUploads
                    {...current}
                    position={finished + 1}
                    total={finished + 1 + waiting.length}
                    onCancel={andFocusOnChoose(queue.cancel)}
                />
            )}

            {failed.length > 0 && (
                <FailedUploads
                    uploads={failed}
                    onTryAgain={andFocusOnChoose(queue.tryAgain)}
                    onClose={andFocusOnChoose(queue.forgetFailed)}
                />
            )}
        </div>
    );
}
