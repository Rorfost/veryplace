import { placesOf } from "@/lib/screen-places";

/** A place in the notes: the ID of a note, "new" for a new one, or nothing for the list. */
export type { Place } from "@/lib/screen-places";

export const { usePlace, openPlace, PlaceLink } = placesOf("/notes");
