import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { forgetNote, showNote } from "./note-cache";
import { type Note, noteKey } from "./queries";

export function usePinNote(noteId: string) {
    const queryClient = useQueryClient();

    function show(pinned: boolean) {
        const note = queryClient.getQueryData<Note>(noteKey(noteId));

        if (note) {
            showNote(queryClient, { ...note, pinned });
        }
    }

    return useMutation<unknown, ApiError, boolean>({
        mutationFn: (pinned) =>
            api.patch(withIds("/notes/{noteId}", { noteId }), { pinned }),
        onMutate: show,
        onError: (_error, pinned) => show(!pinned),
    });
}

/** The note goes to the trash. "useRestoreNote" brings it back. */
export function useDeleteNote(noteId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(withIds("/notes/{noteId}", { noteId })),
        onSuccess: () => forgetNote(queryClient, noteId),
    });
}

export function useRestoreNote(noteId: string) {
    const queryClient = useQueryClient();

    return useMutation<Note, ApiError, void>({
        mutationFn: () =>
            api.post(
                withIds("/notes/{noteId}/restore", { noteId }),
            ) as Promise<Note>,
        onSuccess: (note) => showNote(queryClient, note),
    });
}
