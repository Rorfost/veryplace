import type { InfiniteData, QueryClient } from "@tanstack/react-query";
import { isMine } from "@/features/access/own-thing";
import { wasOpenForPeople } from "@/features/access/queries";
import { plainTextOf } from "./editor/note-content";
import {
    type Note,
    type NoteListFilter,
    NOTE_LISTS_KEY,
    type NotePreview,
    noteKey,
    type Notes,
} from "./queries";

/** The backend sends the same number of characters. */
const PREVIEW_LENGTH = 200;

/** Shows a new or changed note at once, also in the lists, without asking the backend again. */
export function showNote(queryClient: QueryClient, note: Note) {
    queryClient.setQueryData(noteKey(note.id), note);

    // The lists have only the own notes.
    if (!isMine(note.access)) {
        return;
    }

    const isShared =
        note.share?.status === "ACTIVE" ||
        wasOpenForPeople(queryClient, { kind: "NOTE", itemId: note.id });
    const preview = toPreview(note, isShared);

    changeLists(queryClient, (list, filter) => {
        if (filter.tagId && !note.tagIds.includes(filter.tagId)) {
            return takeOutOfList(list, note.id);
        }

        if (filter.search) {
            return changeInList(list, preview);
        }

        // Only the backend knows if another note is in this collection too.
        return filter.collectionId && !hasNote(list, note.id)
            ? list
            : putIntoList(list, preview);
    });
}

/** After the user deleted a note. */
export function forgetNote(queryClient: QueryClient, noteId: string) {
    // Its page is still open for a moment, and must not ask for a note that is gone.
    queryClient.removeQueries({ queryKey: noteKey(noteId), type: "inactive" });

    changeLists(queryClient, (list) => takeOutOfList(list, noteId));

    // The next page moves up by one note.
    void queryClient.invalidateQueries({ queryKey: NOTE_LISTS_KEY });
}

function toPreview(
    { id, title, content, tagIds, pinned, createdAt, changedAt }: Note,
    isShared: boolean,
): NotePreview {
    return {
        id,
        title,
        tagIds,
        pinned,
        createdAt,
        changedAt,
        isShared,
        preview: plainTextOf(content).slice(0, PREVIEW_LENGTH),
        found: null,
    };
}

const hasNote = ({ pages }: InfiniteData<Notes>, noteId: string) =>
    pages.some(({ items }) => items.some(({ id }) => id === noteId));

function changeLists(
    queryClient: QueryClient,
    change: (
        list: InfiniteData<Notes>,
        filter: NoteListFilter,
    ) => InfiniteData<Notes>,
) {
    const lists = queryClient.getQueriesData<InfiniteData<Notes>>({
        queryKey: NOTE_LISTS_KEY,
    });

    for (const [key, list] of lists) {
        if (list) {
            queryClient.setQueryData(
                key,
                change(list, key.at(-1) as NoteListFilter),
            );
        }
    }
}

const takeOutOfList = (list: InfiniteData<Notes>, noteId: string) =>
    changeItems(list, (items) => items.filter(({ id }) => id !== noteId));

/** Only the backend knows which notes fit a search. So the found notes stay, and none moves while the user writes. */
const changeInList = (list: InfiniteData<Notes>, note: NotePreview) =>
    changeItems(list, (items) =>
        items.map((item) =>
            item.id === note.id ? { ...note, found: item.found } : item,
        ),
    );

function putIntoList(list: InfiniteData<Notes>, note: NotePreview) {
    const hasMore = list.pages.at(-1)?.nextCursor !== null;

    return changeItems(list, (items) => {
        const sorted = [note, ...items.filter(({ id }) => id !== note.id)].sort(
            byPlace,
        );

        // Behind the last one there may be others that we do not know yet.
        const isLast = sorted.at(-1) === note;

        return hasMore && isLast ? sorted.slice(0, -1) : sorted;
    });
}

/** The same order as in the backend. */
function byPlace(one: NotePreview, other: NotePreview) {
    return (
        Number(other.pinned) - Number(one.pinned) ||
        Date.parse(other.changedAt) - Date.parse(one.changedAt)
    );
}

/** Keeps the pages, because a later reload asks for the same number of them. */
function changeItems(
    { pages, pageParams }: InfiniteData<Notes>,
    change: (items: NotePreview[]) => NotePreview[],
): InfiniteData<Notes> {
    const items = change(pages.flatMap((page) => page.items));
    let start = 0;

    return {
        pageParams,
        pages: pages.map((page, index) => {
            const isLast = index === pages.length - 1;
            const end = isLast ? items.length : start + page.items.length;
            const own = items.slice(start, end);
            start = end;

            return {
                items: own,
                // The next page starts after the note that is the last one now.
                nextCursor:
                    page.nextCursor && (own.at(-1)?.id ?? page.nextCursor),
            };
        }),
    };
}
