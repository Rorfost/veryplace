import {
    type InfiniteData,
    keepPreviousData,
    useInfiniteQuery,
    useQuery,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import type { NoteContent } from "./editor/note-content";

export type Note = Omit<ApiAnswer<"get", "/notes/{noteId}">, "content"> & {
    content: NoteContent;
};

export type Notes = ApiAnswer<"get", "/notes">;

/** A note in the list, with only the beginning of its text. */
export type NotePreview = Notes["items"][number];

/** The folder and the tags of a note. */
export type NoteGroups = Pick<Note, "folderId" | "tagIds"> & {
    /** Where a new note goes too. Only the start of a note needs it. */
    collectionId?: string;
};

/** Which notes a list shows. An empty part does not matter. */
export type NoteFilter = { folderId?: string; tagId?: string };

/** The notes of a filter that have all words of a search. */
export type NoteListFilter = NoteFilter & { search?: string };

/** Every request about the notes of the user starts with it. */
export const NOTES_KEY = ["notes"];

export const NOTE_LISTS_KEY = [...NOTES_KEY, "list"];

/** The notes that are or were open. */
export const SAVED_NOTES_KEY = [...NOTES_KEY, "one"];

export const noteKey = (noteId: string) => [...SAVED_NOTES_KEY, noteId];

/** The pinned notes first, then the ones that changed last. A search has its own order. They come in pages. */
export function useNotes(filter: NoteListFilter) {
    return useInfiniteQuery<
        Notes,
        ApiError,
        InfiniteData<Notes>,
        readonly unknown[],
        string | null
    >({
        queryKey: [...NOTE_LISTS_KEY, filter],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/notes", {
                signal,
                query: { ...filter, ...(cursor && { cursor }) },
            }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
        // The old list stays for the short time until the new one arrives.
        placeholderData: keepPreviousData,
    });
}

export function loadNote(noteId: string, signal?: AbortSignal) {
    // The backend checks each part of the text, so it always fits to our editor.
    return api.get(withIds("/notes/{noteId}", { noteId }), {
        signal,
    }) as Promise<Note>;
}

/**
 * Asks again when the user comes back to the window, because another device may have changed it.
 *
 * @param isOnlyHere true for a new note, which VeryPlace cannot know before we saved it
 */
export function useNote(noteId: string, isOnlyHere: boolean) {
    return useQuery<Note, ApiError>({
        queryKey: noteKey(noteId),
        queryFn: ({ signal }) => loadNote(noteId, signal),
        enabled: ({ state }) => !isOnlyHere || state.data !== undefined,
        // For a user who looks through many notes and comes back.
        staleTime: 5000,
    });
}
