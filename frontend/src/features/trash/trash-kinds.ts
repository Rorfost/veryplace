import type { QueryClient } from "@tanstack/react-query";
import { BOOKMARKS_KEY } from "@/features/bookmarks/queries";
import { reloadCollections } from "@/features/collections/mutations";
import { FILES_KEY } from "@/features/files/queries";
import { NOTES_KEY } from "@/features/notes/queries";
import { TASKS_KEY } from "@/features/tasks/queries";
import { VOTES_KEY } from "@/features/votes/queries";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import type { TrashedItem } from "./queries";

type TrashKind = {
    restore: (id: string) => Promise<unknown>;
    /** Loads everything again that shows items of this kind. */
    reload: (queryClient: QueryClient) => void;
};

/** What is different for each kind of item. A new kind with a trash only needs a new entry. */
export const trashKinds: Record<TrashedItem["kind"], TrashKind> = {
    NOTE: {
        restore: (noteId) =>
            api.post(withIds("/notes/{noteId}/restore", { noteId })),
        reload: (queryClient) => {
            void queryClient.invalidateQueries({ queryKey: NOTES_KEY });
            void reloadCollections(queryClient);
        },
    },
    TASK: {
        restore: (taskId) =>
            api.post(withIds("/tasks/{taskId}/restore", { taskId })),
        reload: (queryClient) => {
            void queryClient.invalidateQueries({ queryKey: TASKS_KEY });
            void reloadCollections(queryClient);
        },
    },
    BOOKMARK: {
        restore: (bookmarkId) =>
            api.post(
                withIds("/bookmarks/{bookmarkId}/restore", { bookmarkId }),
            ),
        reload: (queryClient) => {
            void queryClient.invalidateQueries({ queryKey: BOOKMARKS_KEY });
            void reloadCollections(queryClient);
        },
    },
    FILE: {
        restore: (fileId) =>
            api.post(withIds("/files/{fileId}/restore", { fileId })),
        // Also the space, because files in the trash still use it.
        reload: (queryClient) =>
            void queryClient.invalidateQueries({ queryKey: FILES_KEY }),
    },
    COLLECTION: {
        restore: (collectionId) =>
            api.post(
                withIds("/collections/{collectionId}/restore", {
                    collectionId,
                }),
            ),
        reload: (queryClient) => void reloadCollections(queryClient),
    },
    VOTE: {
        restore: (voteId) =>
            api.post(withIds("/votes/{voteId}/restore", { voteId })),
        reload: (queryClient) =>
            void queryClient.invalidateQueries({ queryKey: VOTES_KEY }),
    },
};
