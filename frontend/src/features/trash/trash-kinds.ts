import type { QueryClient } from "@tanstack/react-query";
import { BOOKMARKS_KEY } from "@/features/bookmarks/queries";
import { reloadCollections } from "@/features/collections/mutations";
import { FILES_KEY } from "@/features/files/queries";
import { reloadFolders } from "@/features/groups/group-queries";
import { NOTES_KEY } from "@/features/notes/queries";
import { TASKS_KEY } from "@/features/tasks/queries";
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
            void reloadFolders(queryClient, "noteFolder");
        },
    },
    TASK: {
        restore: (taskId) =>
            api.post(withIds("/tasks/{taskId}/restore", { taskId })),
        reload: (queryClient) =>
            void queryClient.invalidateQueries({ queryKey: TASKS_KEY }),
    },
    BOOKMARK: {
        restore: (bookmarkId) =>
            api.post(
                withIds("/bookmarks/{bookmarkId}/restore", { bookmarkId }),
            ),
        reload: (queryClient) => {
            void queryClient.invalidateQueries({ queryKey: BOOKMARKS_KEY });
            void reloadFolders(queryClient, "bookmarkFolder");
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
};
