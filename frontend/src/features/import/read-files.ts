import {
    type BookmarkFolder,
    isBookmarkFile,
    readBookmarks,
} from "./read-bookmarks";
import { type FoundNote, isNoteFile, readNote } from "./read-notes";

export type FoundThings = {
    folders: BookmarkFolder[];
    notes: FoundNote[];
    /** Names of files that we cannot read. */
    unknown: string[];
};

/** A browser with 10,000 bookmarks saves about 3 MB. */
const MAX_BYTES = 20 * 1024 * 1024;

/** The files never leave this browser. Only what the user chooses after that goes to VeryPlace. */
export async function readFiles(
    accountId: string,
    files: File[],
): Promise<FoundThings> {
    const found: FoundThings = { folders: [], notes: [], unknown: [] };

    for (const file of files) {
        // Hidden files of a computer and of other apps, such as ".obsidian/app.json".
        const isHidden = /(^|\/)\./.test(file.webkitRelativePath || file.name);

        if (isHidden) {
            continue;
        }

        if (!isNoteFile(file.name) || file.size > MAX_BYTES) {
            found.unknown.push(file.name);
            continue;
        }

        const text = await file.text();

        if (isBookmarkFile(text)) {
            found.folders.push(...readBookmarks(text));
            continue;
        }

        const note = await readNote(accountId, file, text);

        if (note) {
            found.notes.push(note);
        }
    }

    return found;
}
