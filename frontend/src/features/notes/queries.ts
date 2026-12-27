import {
    type InfiniteData,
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

/** Every request about the notes of the user starts with it. */
export const NOTES_KEY = ["notes"];

export const NOTE_LISTS_KEY = [...NOTES_KEY, "list"];

export const noteKey = (noteId: string) => [...NOTES_KEY, "one", noteId];

/** The pinned notes first, then the ones that changed last. They come in pages. */
export function useNotes() {
    return useInfiniteQuery<
        Notes,
        ApiError,
        InfiniteData<Notes>,
        string[],
        string | null
    >({
        queryKey: NOTE_LISTS_KEY,
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/notes", { signal, query: cursor ? { cursor } : {} }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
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
