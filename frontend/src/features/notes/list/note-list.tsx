import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { LoadingIndicator } from "@/components/ui/spinner";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import type { Place } from "../notes-address";
import { useNotes } from "../queries";
import { NoteRow } from "./note-row";

/** The notes of the user, the pinned ones first. */
export function NoteList({ place }: { place: Place }) {
    const notes = useNotes();
    const items = notes.data?.pages.flatMap((page) => page.items) ?? [];

    if (notes.isPending) {
        return (
            <LoadingIndicator className="px-3">
                Loading your notes…
            </LoadingIndicator>
        );
    }

    if (notes.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load your notes"
                message={notes.error.message}
                loading={notes.isFetching}
                onTryAgain={() => notes.refetch()}
            />
        );
    }

    if (items.length === 0) {
        return (
            <div className="px-3">
                <NoItemsYet text="Your notes will be here. Start to write, and everything saves by itself." />
            </div>
        );
    }

    const count = countOf(items.length, "note");

    return (
        <>
            <ul className="flex flex-col gap-0.5">
                {items.map((note) => (
                    <NoteRow
                        key={note.id}
                        note={note}
                        isOpen={note.id === place}
                        now={notes.dataUpdatedAt}
                    />
                ))}
            </ul>

            <ListEnd
                className="mt-4 px-3"
                query={notes}
                shown={`${count} shown`}
                problem="We could not load the older notes"
            >
                {notes.hasNextPage ? `${count} shown` : count}
            </ListEnd>
        </>
    );
}
