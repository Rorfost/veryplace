import { type InfiniteData, QueryClient } from "@tanstack/react-query";
import { expect, test } from "vitest";
import type { NoteContent } from "./editor/note-content";
import { forgetNote, showNote } from "./note-cache";
import {
    type Note,
    NOTE_LISTS_KEY,
    type NoteFilter,
    type NoteListFilter,
    noteKey,
    type Notes,
} from "./queries";
import { toAnOwnThing } from "@/features/access/own-thing";

const content: NoteContent = {
    type: "doc",
    content: [
        { type: "paragraph", content: [{ type: "text", text: "New text" }] },
    ],
};

const note = (id: string, day: number, pinned = false): Note => ({
    id,
    access: toAnOwnThing,
    isWrittenByMe: true,
    writtenBy: null,
    title: `Note ${id}`,
    content,
    tagIds: [],
    pinned,
    share: null,
    version: 1,
    createdAt: "2027-01-01T10:00:00Z",
    changedAt: `2027-01-${String(day).padStart(2, "0")}T10:00:00Z`,
});

const item = (id: string, day: number, pinned = false) => {
    const { content, version, share, access, ...preview } = note(
        id,
        day,
        pinned,
    );
    void content;
    void version;
    void share;
    void access;

    return { ...preview, preview: "Old text", found: null, isShared: false };
};

const keyOf = (filter: NoteListFilter) => [...NOTE_LISTS_KEY, filter];

function listOf(...pages: Notes[]) {
    const queryClient = new QueryClient();
    queryClient.setQueryData<InfiniteData<Notes>>(keyOf({}), {
        pages,
        pageParams: pages.map(() => null),
    });

    return {
        queryClient,
        pages: () =>
            queryClient
                .getQueryData<InfiniteData<Notes>>(keyOf({}))!
                .pages.map(({ items, nextCursor }) => [
                    items.map(({ id }) => id).join(""),
                    nextCursor,
                ]),
    };
}

test("a changed note moves below the pinned ones, and the next page still fits", () => {
    const { queryClient, pages } = listOf(
        { items: [item("p", 1, true), item("a", 9)], nextCursor: "a" },
        { items: [item("b", 8), item("c", 7)], nextCursor: "c" },
    );

    showNote(queryClient, note("c", 10));

    expect(pages()).toEqual([
        ["pc", "c"],
        ["ab", "b"],
    ]);
    expect(queryClient.getQueryData<Note>(noteKey("c"))?.version).toBe(1);
    expect(
        queryClient.getQueryData<InfiniteData<Notes>>(keyOf({}))!.pages[0]
            .items[1].preview,
    ).toBe("New text");
});

test("a new note comes first, and an old one that is not pinned anymore goes back", () => {
    const { queryClient, pages } = listOf({
        items: [item("p", 1, true), item("a", 9)],
        nextCursor: "a",
    });

    showNote(queryClient, note("n", 10));
    expect(pages()).toEqual([["pna", "a"]]);

    // Behind the last one there may be notes that nobody loaded yet.
    showNote(queryClient, note("p", 1));
    expect(pages()).toEqual([["na", "a"]]);
});

test("a deleted note disappears", () => {
    const { queryClient, pages } = listOf({
        items: [item("a", 9), item("b", 8)],
        nextCursor: null,
    });
    queryClient.setQueryData(noteKey("b"), note("b", 8));

    forgetNote(queryClient, "b");

    expect(pages()).toEqual([["a", null]]);
    expect(queryClient.getQueryData(noteKey("b"))).toBeUndefined();
});

/** One list for each filter, all with the same notes. */
function listsWith(filters: NoteFilter[], items: Notes["items"] = []) {
    const queryClient = new QueryClient();

    for (const filter of filters) {
        queryClient.setQueryData<InfiniteData<Notes>>(keyOf(filter), {
            pages: [{ items, nextCursor: null }],
            pageParams: [null],
        });
    }

    const idsIn = (filter: NoteFilter) =>
        queryClient
            .getQueryData<InfiniteData<Notes>>(keyOf(filter))!
            .pages[0].items.map(({ id }) => id);

    return { queryClient, idsInAll: () => filters.map(idsIn) };
}

test("a note is only in the lists of its tags", () => {
    const { queryClient, idsInAll } = listsWith([
        {},
        { tagId: "sea" },
        { tagId: "work" },
    ]);

    const goa = { ...note("goa", 1), tagIds: ["sea", "sun"] };
    showNote(queryClient, goa);
    expect(idsInAll()).toEqual([["goa"], ["goa"], []]);

    showNote(queryClient, { ...goa, tagIds: ["work"] });
    expect(idsInAll()).toEqual([["goa"], [], ["goa"]]);
});

test("a changed note never appears in a collection where it was not", () => {
    const { queryClient, idsInAll } = listsWith(
        [{}, { collectionId: "trips" }],
        [item("a", 9), item("b", 8)],
    );

    showNote(queryClient, note("b", 10));
    showNote(queryClient, note("other", 11));

    expect(idsInAll()).toEqual([
        ["other", "b", "a"],
        ["b", "a"],
    ]);
});

test("a search keeps its notes and their order", () => {
    const queryClient = new QueryClient();
    const key = keyOf({ search: "trip" });
    queryClient.setQueryData<InfiniteData<Notes>>(key, {
        pages: [
            {
                items: [item("a", 9), { ...item("b", 8), found: "…a trip" }],
                nextCursor: null,
            },
        ],
        pageParams: [null],
    });

    showNote(queryClient, note("b", 10));
    showNote(queryClient, note("new", 11));

    const [a, b, ...others] =
        queryClient.getQueryData<InfiniteData<Notes>>(key)!.pages[0].items;

    expect(a.id).toBe("a");
    expect(b).toMatchObject({
        id: "b",
        preview: "New text",
        found: "…a trip",
    });
    expect(others).toEqual([]);

    forgetNote(queryClient, "b");
    expect(
        queryClient.getQueryData<InfiniteData<Notes>>(key)!.pages[0].items,
    ).toEqual([a]);
});
