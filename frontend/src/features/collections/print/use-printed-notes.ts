import { useEffect, useState } from "react";
import type { NoteContent } from "@/features/notes/editor/note-content";

export type PrintedNote = { content: NoteContent; picturesAddress: string };

/** Fast, and still far from the limits of our backend. */
const AT_ONCE = 4;

/**
 * Loads the full text of all notes, some at a time.
 *
 * @param load it must stay the same function
 */
export function usePrintedNotes(
    noteIds: string[],
    load: (noteId: string) => Promise<PrintedNote>,
) {
    /** "null" is a note that did not load. */
    const [notes, setNotes] = useState<Record<string, PrintedNote | null>>({});
    const [round, setRound] = useState(1);
    const ids = noteIds.join();

    useEffect(() => {
        let isOpen = true;
        const waiting = ids === "" ? [] : ids.split(",");

        async function loadNext() {
            for (
                let noteId = waiting.shift();
                noteId && isOpen;
                noteId = waiting.shift()
            ) {
                const id = noteId;
                const note = await load(id).catch(() => null);

                if (isOpen) {
                    setNotes((notes) => ({ ...notes, [id]: note }));
                }
            }
        }

        for (let i = 0; i < AT_ONCE; i++) {
            void loadNext();
        }

        return () => {
            isOpen = false;
        };
    }, [ids, load, round]);

    const isMissing = noteIds.some((id) => notes[id] === null);

    return {
        notes,
        ready: noteIds.filter((id) => notes[id] !== undefined).length,
        isMissing,
        tryAgain() {
            setNotes({});
            setRound(round + 1);
        },
    };
}
