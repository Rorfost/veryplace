import { cn } from "cn";
import { toWords } from "@/components/found-text";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { NothingHere } from "@/components/nothing-here";
import { LoadingIndicator } from "@/components/ui/spinner";
import { openGroupFilter } from "@/features/groups/group-filter";
import { useGroups } from "@/features/groups/group-queries";
import { SeveralToCollection } from "@/features/collections/existing-things-dialog";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import type { Place } from "../notes-address";
import { type NoteFilter, useNotes } from "../queries";
import { NoteRow } from "./note-row";

type NoteListProps = {
    place: Place;
    filter: NoteFilter;
    /** The words that the user looks for. Empty without a search. */
    search: string;
    onClearSearch: () => void;
};

/** The notes of the user, the pinned ones first. Or the ones that a search found. */
export function NoteList({
    place,
    filter,
    search,
    onClearSearch,
}: NoteListProps) {
    const notes = useNotes(search ? { ...filter, search } : filter);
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

    const isFiltered = Boolean(filter.collectionId || filter.tagId);

    if (items.length === 0 && search) {
        return (
            <NothingHere
                text={
                    isFiltered
                        ? `Nothing found here for “${search}”.`
                        : `Nothing found for “${search}”.`
                }
                action={isFiltered ? "Search in all notes" : "Clear search"}
                onAction={
                    isFiltered ? () => openGroupFilter({}) : onClearSearch
                }
            />
        );
    }

    if (items.length === 0 && isFiltered) {
        return (
            <NothingHere
                text="No notes here yet. A new note goes here by itself."
                action="Show all notes"
                onAction={() => openGroupFilter({})}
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
    const words = toWords(search);

    return (
        <div
            aria-busy={notes.isPlaceholderData}
            className={cn(
                "transition-opacity duration-150 motion-reduce:transition-none",
                notes.isPlaceholderData && "opacity-60",
            )}
        >
            <SeveralToCollection kind="NOTE" className="ml-0 lg:ml-0.5" />
            <ul className="flex flex-col gap-0.5">
                {items.map((note) => (
                    <NoteRow
                        key={note.id}
                        note={note}
                        tags={tags.data?.filter(({ id }) =>
                            note.tagIds.includes(id),
                        )}
                        words={words}
                        isOpen={note.id === place}
                        now={notes.dataUpdatedAt}
                    />
                ))}
            </ul>

            <ListEnd
                className="mt-4 px-3"
                query={notes}
                shown={`${count} ${search ? "found" : "shown"}`}
                problem="We could not load the older notes"
            >
                {notes.hasNextPage ? `${count} shown` : count}
            </ListEnd>
        </div>
    );
}
