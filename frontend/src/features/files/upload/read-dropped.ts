import { findProblem } from "./check-file";
import type { ChosenFile } from "./upload-queue";

/** The files that the user dropped on the page. */
export function readDropped({ items }: DataTransfer): ChosenFile[] {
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
