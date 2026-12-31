import { useQueryClient } from "@tanstack/react-query";
import { useShareActions } from "@/features/sharing/box/use-share-actions";
import { withIds } from "@/lib/api-path";
import { DASHBOARD_KEY } from "@/lib/query-client";
import { showNote } from "../note-cache";
import { type Note, noteKey } from "../queries";

/** What the user can do with the link to a note. */
export function useNoteSharing(noteId: string) {
    const queryClient = useQueryClient();

    return useShareActions(withIds("/notes/{noteId}/share", { noteId }), {
        onShare: (share) => {
            const note = queryClient.getQueryData<Note>(noteKey(noteId));

            if (note) {
                showNote(queryClient, { ...note, share });
            }

            void queryClient.invalidateQueries({ queryKey: DASHBOARD_KEY });
        },

        onError: ({ status, code }) => {
            // Another tab made or deleted the link, or VeryPlace blocked it.
            if (
                code === "NOTE_ALREADY_SHARED" ||
                status === 403 ||
                status === 404
            ) {
                void queryClient.invalidateQueries({
                    queryKey: noteKey(noteId),
                });
            }
        },
    });
}
