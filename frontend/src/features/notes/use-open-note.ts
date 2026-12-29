import { useState } from "react";
import { type Place, usePlace } from "./notes-address";
import type { NoteFilter, NoteGroups } from "./queries";

/**
 * Which note is open. Without one, a new note is ready. It already has an ID, so nothing changes on
 * the screen when the first letter gives it an address.
 */
export function useOpenNote(filter: NoteFilter, collectionId?: string) {
    const place = usePlace();
    const [visit, setVisit] = useState(() => startVisit(place, filter));

    // The user wrote the first letter of the new note.
    const isSameNote = place !== undefined && place === visit.newId;

    if (visit.place !== place) {
        setVisit(isSameNote ? { ...visit, place } : startVisit(place, filter));
    } else if (!isSameNote && !isSameFilter(visit.filter, filter)) {
        setVisit(startVisit(place, filter));
    }

    return {
        place,
        noteId: visit.newId ?? place!,
        isNew: visit.newId !== undefined,
        groups: { ...toGroups(visit.filter), collectionId },
    };
}

function startVisit(place: Place, filter: NoteFilter) {
    const isNew = place === undefined || place === "new";

    return {
        place,
        filter,
        newId: isNew ? crypto.randomUUID() : undefined,
    };
}

const isSameFilter = (one: NoteFilter, other: NoteFilter) =>
    one.folderId === other.folderId && one.tagId === other.tagId;

/** A new note goes where the user looks now. */
const toGroups = ({ folderId, tagId }: NoteFilter): NoteGroups => ({
    folderId: folderId ?? null,
    tagIds: tagId ? [tagId] : [],
});
