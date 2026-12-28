import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { reloadFolders } from "@/features/groups/group-queries";
import { forgetNote, showNote } from "./note-cache";
import { type Note, noteKey } from "./queries";
import { showProblem } from "@/components/show-problem";

type NoteChange = Partial<Pick<Note, "pinned" | "folderId" | "tagIds">>;

/** Changes where a note is, and not its text. The user sees the change at once. */
export function useChangeNote(noteId: string) {
    const queryClient = useQueryClient();

    /** Returns the values from before. */
    function show(change: NoteChange): NoteChange {
        const note = queryClient.getQueryData<Note>(noteKey(noteId));

        if (!note) {
            return {};
        }

        showNote(queryClient, { ...note, ...change });

        return Object.fromEntries(
            Object.entries(note).filter(([name]) => name in change),
        );
    }

    return useMutation<unknown, ApiError, NoteChange, NoteChange>({
        mutationFn: (change) =>
            api.patch(withIds("/notes/{noteId}", { noteId }), change),
        // One after the other, so the last click always wins.
        scope: { id: `note ${noteId}` },
        onMutate: show,
        onError: (error, _change, before = {}) => {
            show(before);
            showProblem(error);
        },
        onSettled: (_answer, _error, { folderId }) => {
            if (folderId !== undefined) {
                void reloadFolders(queryClient, "noteFolder");
            }
        },
    });
}

/** The note goes to the trash. "useRestoreNote" brings it back. */
export function useDeleteNote(noteId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(withIds("/notes/{noteId}", { noteId })),
        onSuccess: () => {
            forgetNote(queryClient, noteId);
            void reloadFolders(queryClient, "noteFolder");
        },
    });
}

export function useRestoreNote(noteId: string) {
    const queryClient = useQueryClient();

    return useMutation<Note, ApiError, void>({
        mutationFn: () =>
            api.post(
                withIds("/notes/{noteId}/restore", { noteId }),
            ) as Promise<Note>,
        onSuccess: (note) => {
            showNote(queryClient, note);
            void reloadFolders(queryClient, "noteFolder");
        },
    });
}
