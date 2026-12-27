import { cn } from "cn";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { Button } from "@/components/ui/button";
import { LoadingIndicator } from "@/components/ui/spinner";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { useGroups } from "../groups/group-queries";
import { openFilter } from "../groups/note-filter";
import type { Place } from "../notes-address";
import { type NoteFilter, useNotes } from "../queries";
import { NoteRow } from "./note-row";

type NoteListProps = { place: Place; filter: NoteFilter };

/** The notes of the user, the pinned ones first. */
export function NoteList({ place, filter }: NoteListProps) {
    const notes = useNotes(filter);
    const tags = useGroups("tag");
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

    if (items.length === 0 && (filter.folderId || filter.tagId)) {
        return (
            <div className="flex flex-col items-start gap-4 px-3">
                <p className="text-pretty text-muted-foreground">
                    No notes here yet. A new note goes here by itself.
                </p>
                <Button
                    variant="outline"
                    size="sm"
                    onClick={() => openFilter({})}
                >
                    Show all notes
                </Button>
            </div>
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
        <div
            className={cn(
                "transition-opacity duration-150 motion-reduce:transition-none",
                notes.isPlaceholderData && "opacity-60",
            )}
        >
            <ul className="flex flex-col gap-0.5">
                {items.map((note) => (
                    <NoteRow
                        key={note.id}
                        note={note}
                        tags={tags.data?.filter(({ id }) =>
                            note.tagIds.includes(id),
                        )}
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
        </div>
    );
}
