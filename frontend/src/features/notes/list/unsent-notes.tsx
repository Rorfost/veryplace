import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { plainTextOf } from "../editor/note-content";
import { PlaceLink } from "../notes-address";
import type { Draft } from "../saving/drafts";
import { describeNote } from "./describe-note";

/** Texts that are only in this browser. Without one, it shows nothing. */
export function UnsentNotes({ notes }: { notes: Draft[] }) {
    if (notes.length === 0) {
        return null;
    }

    return (
        <Alert variant="warning" className="mb-4">
            <AlertTitle>Not saved yet</AlertTitle>
            <AlertDescription>
                VeryPlace does not have the last changes of these notes. They
                are safe in this browser. Open one to see why.
            </AlertDescription>

            <ul>
                {notes.map(({ noteId, title, content }) => (
                    <li key={noteId}>
                        <PlaceLink
                            place={noteId}
                            className="flex min-h-control items-center rounded-sm font-semibold underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                        >
                            <span dir="auto" className="truncate">
                                {
                                    describeNote({
                                        title: title || null,
                                        preview: plainTextOf(content),
                                        found: null,
                                    }).name
                                }
                            </span>
                        </PlaceLink>
                    </li>
                ))}
            </ul>
        </Alert>
    );
}
