import { queryOptions, useMutation, useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { startDownload } from "@/lib/start-download";

export type SharedCollection = ApiAnswer<"get", "/shared-collection">;

export type SharedThing = SharedCollection["things"][number];

export const sharedCollectionKey = (visitKey: string) => [
    "shared-collection",
    visitKey,
];

/** The backend finds the collection with the key, so its ID is never in an address. */
export const withVisit = (visitKey: string) => ({ "X-Visit-Key": visitKey });

/** What visitors see now. It loads again when they come back to this tab. */
export const useSharedCollection = (visitKey: string) =>
    useQuery<SharedCollection, ApiError>({
        queryKey: sharedCollectionKey(visitKey),
        queryFn: ({ signal }) =>
            api.get("/shared-collection", {
                signal,
                headers: withVisit(visitKey),
            }),
    });

export const sharedNoteQuery = (visitKey: string, noteId: string) =>
    queryOptions({
        queryKey: [...sharedCollectionKey(visitKey), "notes", noteId],
        queryFn: ({ signal }) =>
            api.get(withIds("/shared-collection/notes/{noteId}", { noteId }), {
                signal,
                headers: withVisit(visitKey),
            }),
    });

export const useSharedNote = (visitKey: string, noteId: string) =>
    useQuery(sharedNoteQuery(visitKey, noteId));

/** Asks for the address of the file, and the browser saves it. */
export const useDownload = (visitKey: string, fileId: string) =>
    useMutation<{ downloadUrl: string }, ApiError>({
        mutationFn: () =>
            api.post(
                withIds("/shared-collection/files/{fileId}/downloads", {
                    fileId,
                }),
                undefined,
                { headers: withVisit(visitKey) },
            ),
        onSuccess: ({ downloadUrl }) => startDownload(downloadUrl),
    });
