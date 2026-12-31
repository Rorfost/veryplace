import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import type { NoteContent } from "../editor/note-content";
import { showNote } from "../note-cache";
import { type Note, noteKey } from "../queries";

type OldVersions = ApiAnswer<"get", "/notes/{noteId}/versions">;

export type OldVersion = OldVersions["items"][number];

type OldText = Omit<
    ApiAnswer<"get", "/notes/{noteId}/versions/{versionId}">,
    "content"
> & { content: NoteContent };

const versionsKey = (noteId: string) => [...noteKey(noteId), "versions"];

/** Always asks again, because every minute of writing can add one. */
export function useOldVersions(noteId: string) {
    return useQuery<OldVersions, ApiError>({
        queryKey: versionsKey(noteId),
        queryFn: ({ signal }) =>
            api.get(withIds("/notes/{noteId}/versions", { noteId }), {
                signal,
            }),
        staleTime: 0,
        gcTime: 0,
    });
}

/** The text of an old version never changes. */
export function useOldText(noteId: string, versionId: string) {
    return useQuery<OldText, ApiError>({
        queryKey: [...versionsKey(noteId), versionId],
        queryFn: ({ signal }) =>
            api.get(
                withIds("/notes/{noteId}/versions/{versionId}", {
                    noteId,
                    versionId,
                }),
                { signal },
            ) as Promise<OldText>,
        staleTime: Infinity,
    });
}

export function useBringBack(noteId: string) {
    const queryClient = useQueryClient();

    return useMutation<Note, ApiError, string>({
        mutationFn: (versionId) =>
            api.post(
                withIds("/notes/{noteId}/versions/{versionId}/restore", {
                    noteId,
                    versionId,
                }),
            ) as Promise<Note>,
        onSuccess: (note) => showNote(queryClient, note),
        onError: showProblem,
    });
}

/** @param versionId empty deletes all of them */
export function useDeleteVersions(noteId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, string | undefined>({
        mutationFn: (versionId) =>
            versionId
                ? api.delete(
                      withIds("/notes/{noteId}/versions/{versionId}", {
                          noteId,
                          versionId,
                      }),
                  )
                : api.delete(withIds("/notes/{noteId}/versions", { noteId })),
        onSuccess: () =>
            queryClient.invalidateQueries({
                queryKey: versionsKey(noteId),
                exact: true,
            }),
    });
}
