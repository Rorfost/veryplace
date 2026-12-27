import { CheckIcon, CloudOffIcon } from "lucide-react";
import type { SaveState } from "../saving/note-saver";

/** Next to the tools. "NoteProblem" explains it when something is wrong. */
export function SaveStatus({ state }: { state: SaveState }) {
    const isSaved = state.status === "saved";
    const isSaving = state.status === "saving";

    return (
        <p className="flex h-9 shrink-0 items-center gap-1.5 px-2 text-sm text-muted-foreground">
            {isSaving && "Saving…"}

            {isSaved && (
                <>
                    <CheckIcon aria-hidden="true" className="size-4" />
                    Saved
                </>
            )}

            {!isSaved && !isSaving && (
                <>
                    <CloudOffIcon
                        aria-hidden="true"
                        className="size-4 text-warning"
                    />
                    Not saved
                </>
            )}
        </p>
    );
}
