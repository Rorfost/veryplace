import { useEffect, useEffectEvent, useState } from "react";

type FileDropOptions = {
    /** The page behind gets nothing, for example while a dialog is open. */
    comesFirst?: boolean;
};

/**
 * Lets the user drop files on any place of the page. Returns true while files are over the page.
 */
export function useFileDrop(
    onDrop: (data: DataTransfer) => void,
    { comesFirst = false }: FileDropOptions = {},
) {
    const [isOver, setIsOver] = useState(false);
    const takeFiles = useEffectEvent(onDrop);

    useEffect(() => {
        /** True when the event is about files. Then nobody else needs it. */
        function takes(event: DragEvent) {
            if (!hasFiles(event)) {
                return false;
            }

            // Otherwise the browser opens the file in place of our page.
            event.preventDefault();

            if (comesFirst) {
                event.stopPropagation();
            }

            return true;
        }

        function onDragOver(event: DragEvent) {
            if (takes(event)) {
                setIsOver(true);
            }
        }

        function onDragLeave({ relatedTarget }: DragEvent) {
            // Between two parts of the page, it names the next one.
            if (relatedTarget === null) {
                setIsOver(false);
            }
        }

        function onDropFiles(event: DragEvent) {
            if (takes(event)) {
                setIsOver(false);
                takeFiles(event.dataTransfer!);
            }
        }

        // The browser asks the window first on the way down ("capture"), and last on the way up.
        window.addEventListener("dragover", onDragOver, comesFirst);
        window.addEventListener("dragleave", onDragLeave, comesFirst);
        window.addEventListener("drop", onDropFiles, comesFirst);

        return () => {
            window.removeEventListener("dragover", onDragOver, comesFirst);
            window.removeEventListener("dragleave", onDragLeave, comesFirst);
            window.removeEventListener("drop", onDropFiles, comesFirst);
        };
    }, [comesFirst]);

    return isOver;
}

/** The user can also drag a word or a picture of the page. */
function hasFiles({ dataTransfer }: DragEvent) {
    return dataTransfer?.types.includes("Files") ?? false;
}
