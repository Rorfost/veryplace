import { useEffect, useEffectEvent, useState } from "react";
import { findProblem } from "./check-file";
import type { ChosenFile } from "./upload-queue";

/**
 * Lets the user drop files on any place of the page. Returns true while files are over the page.
 */
export function useFileDrop(onDrop: (files: ChosenFile[]) => void) {
    const [isOver, setIsOver] = useState(false);
    const takeFiles = useEffectEvent(onDrop);

    useEffect(() => {
        function onDragOver(event: DragEvent) {
            if (hasFiles(event)) {
                // Otherwise the browser opens the file in place of our page.
                event.preventDefault();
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
            if (hasFiles(event)) {
                event.preventDefault();
                setIsOver(false);
                takeFiles(readFiles(event.dataTransfer!));
            }
        }

        window.addEventListener("dragover", onDragOver);
        window.addEventListener("dragleave", onDragLeave);
        window.addEventListener("drop", onDropFiles);

        return () => {
            window.removeEventListener("dragover", onDragOver);
            window.removeEventListener("dragleave", onDragLeave);
            window.removeEventListener("drop", onDropFiles);
        };
    }, []);

    return isOver;
}

/** The user can also drag a word or a picture of the page. */
function hasFiles({ dataTransfer }: DragEvent) {
    return dataTransfer?.types.includes("Files") ?? false;
}

function readFiles({ items }: DataTransfer): ChosenFile[] {
    return [...items].flatMap((item) => {
        const file = item.getAsFile();

        if (!file) {
            return [];
        }

        // For the browser, a folder is also a file, but one that nobody can read.
        const isFolder = item.webkitGetAsEntry()?.isDirectory ?? false;

        return {
            file,
            problem: isFolder
                ? "This is a folder. Put it into a ZIP file first."
                : findProblem(file),
        };
    });
}
