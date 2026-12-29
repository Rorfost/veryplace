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

const content: NoteContent = {
    type: "doc",
    content: [
        { type: "paragraph", content: [{ type: "text", text: "New text" }] },
    ],
};

const note = (id: string, day: number, pinned = false): Note => ({
    id,
    title: `Note ${id}`,
    content,
    folderId: null,
    tagIds: [],
    pinned,
    share: null,
    version: 1,
    createdAt: "2027-01-01T10:00:00Z",
    changedAt: `2027-01-${String(day).padStart(2, "0")}T10:00:00Z`,
});

const item = (id: string, day: number, pinned = false) => {
    const { content, version, share, ...preview } = note(id, day, pinned);
    void content;
    void version;
    void share;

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

test("a note is only in the lists of its folder and its tags", () => {
    const queryClient = new QueryClient();
    const idsIn = (filter: NoteFilter) =>
        queryClient
            .getQueryData<InfiniteData<Notes>>(keyOf(filter))!
            .pages[0].items.map(({ id }) => id);

    const filters: NoteFilter[] = [
        {},
        { folderId: "trips" },
        { tagId: "sea" },
        { folderId: "trips", tagId: "sea" },
        { folderId: "work" },
    ];

    for (const filter of filters) {
        queryClient.setQueryData<InfiniteData<Notes>>(keyOf(filter), {
            pages: [{ items: [], nextCursor: null }],
            pageParams: [null],
        });
    }

    const goa = {
        ...note("goa", 1),
        folderId: "trips",
        tagIds: ["sea", "sun"],
    };
    showNote(queryClient, goa);
    expect(filters.map((filter) => idsIn(filter).length)).toEqual([
        1, 1, 1, 1, 0,
    ]);

    showNote(queryClient, { ...goa, folderId: "work", tagIds: [] });
    expect(filters.map((filter) => idsIn(filter).length)).toEqual([
        1, 0, 0, 0, 1,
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
