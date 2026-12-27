import { useState } from "react";
import { type Place, usePlace } from "./notes-address";

/**
 * Which note is open. Without one, a new note is ready. It already has an ID, so nothing changes on
 * the screen when the first letter gives it an address.
 */
export function useOpenNote() {
    const place = usePlace();
    const [visit, setVisit] = useState(() => startVisit(place));

    if (visit.place !== place) {
        const isSameNote = place !== undefined && place === visit.newId;

        setVisit(isSameNote ? { ...visit, place } : startVisit(place));
    }

    return {
        place,
        noteId: visit.newId ?? place!,
        isNew: visit.newId !== undefined,
    };
}

function startVisit(place: Place) {
    const isNew = place === undefined || place === "new";

    return { place, newId: isNew ? crypto.randomUUID() : undefined };
}
