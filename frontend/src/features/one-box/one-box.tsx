import { useId, useRef } from "react";
import { PaperclipIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { findProblem } from "@/features/files/upload/check-file";
import { useUploads } from "@/features/files/upload/uploads-provider";
import { quietButton } from "@/features/groups/tag-picker";
import { countOf } from "@/lib/count-of";
import { AddedThings } from "./added-things";
import { BoxUploads } from "./box-uploads";
import { readInput } from "./read-input";
import { SecretOffer } from "./secret-offer";
import type { Target } from "./things";
import { useOneBox } from "./use-one-box";
import { readPastedFiles, usePagePaste } from "./use-page-paste";

type OneBoxProps = Target & {
    /** What is in the box at the beginning. */
    start?: string;
    /** More buttons next to "Files". */
    children?: React.ReactNode;
};

/** The user pastes, types or drops anything, and it becomes the right kind of thing. */
export function OneBox({
    start,
    collectionId,
    isOthers,
    children,
}: OneBoxProps) {
    const box = useOneBox({ collectionId, isOthers }, start);
    const { queue } = useUploads();
    const formId = useId();
    const fileInput = useRef<HTMLInputElement>(null);

    const upload = (files: File[]) =>
        queue.add(
            files.map((file) => ({ file, problem: findProblem(file) })),
            collectionId,
        );

    usePagePaste((data) => {
        const files = readPastedFiles(data);

        if (files.length > 0) {
            upload(files);
        } else {
            box.add(data.getData("text/plain"));
        }
    });

    function pasteFiles(event: React.ClipboardEvent) {
        const files = readPastedFiles(event.clipboardData);

        if (files.length > 0) {
            event.preventDefault();
            upload(files);
        }
    }

    function addWithEnter(event: React.KeyboardEvent) {
        // On a phone, Enter is the only way to a new line. Some languages also need it to finish a word.
        const hasKeyboard = !window.matchMedia?.("(pointer: coarse)").matches;

        if (
            event.key === "Enter" &&
            !event.shiftKey &&
            !event.nativeEvent.isComposing &&
            hasKeyboard
        ) {
            event.preventDefault();
            box.add(box.typed);
        }
    }

    return (
        <section aria-label="Add something">
            <div className="flex flex-wrap items-end rounded-lg border border-input bg-card p-0.5 transition-[border-color,box-shadow] duration-150 hover:border-input-hover has-[textarea:focus-visible]:border-ring has-[textarea:focus-visible]:ring-1 has-[textarea:focus-visible]:ring-ring motion-reduce:transition-none">
                <form
                    id={formId}
                    // On a phone, the buttons go below it.
                    className="min-w-60 flex-1 max-sm:basis-full"
                    onSubmit={(event) => {
                        event.preventDefault();
                        box.add(box.typed);
                    }}
                >
                    <textarea
                        dir="auto"
                        rows={1}
                        aria-label="Paste, type or drop anything"
                        placeholder="Paste, type or drop anything"
                        autoComplete="off"
                        value={box.typed}
                        onChange={({ target }) => box.setTyped(target.value)}
                        onKeyDown={addWithEnter}
                        onPaste={pasteFiles}
                        className="field-sizing-content block max-h-72 w-full resize-none rounded-lg bg-transparent px-2.5 py-2 text-base outline-none placeholder:text-muted-foreground"
                    />
                </form>

                <div className="flex flex-wrap items-center max-sm:flex-1">
                    <Button
                        variant="ghost"
                        className={quietButton}
                        onClick={() => fileInput.current?.click()}
                    >
                        <PaperclipIcon aria-hidden="true" className="size-4" />
                        Files
                    </Button>
                    {children}

                    {(box.typed.trim() || box.isWorking) && (
                        <Button
                            type="submit"
                            form={formId}
                            size="sm"
                            loading={box.isWorking}
                            className="mx-0.5 ml-auto"
                        >
                            {nameOfButton(box.typed)}
                        </Button>
                    )}
                </div>
            </div>

            <input
                ref={fileInput}
                type="file"
                multiple
                hidden
                aria-label="Files from this device"
                onChange={({ target }) => {
                    upload([...(target.files ?? [])]);
                    // Otherwise the browser says nothing when the user chooses the same file again.
                    target.value = "";
                }}
            />

            {box.secret !== undefined && (
                <SecretOffer
                    secret={box.secret}
                    onSaveAsNote={box.saveSecretAsNote}
                    onClose={box.forgetSecret}
                />
            )}

            <AddedThings
                things={box.added}
                isWorking={box.isWorking}
                onUndo={box.undo}
                onChange={box.change}
            />

            <BoxUploads collectionId={collectionId} />
        </section>
    );
}

/** The user sees what the text will become before saving it. */
function nameOfButton(typed: string) {
    const input = readInput(typed);

    if (!typed.trim() || input.kind === "secret") {
        return "Save";
    }

    if (input.kind === "text") {
        return "Save note";
    }

    return input.addresses.length === 1
        ? "Save bookmark"
        : `Save ${countOf(input.addresses.length, "bookmark")}`;
}
