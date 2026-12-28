import type { QueryClient } from "@tanstack/react-query";
import type { ItemKind } from "@/components/item-kinds";
import { BOOKMARKS_KEY } from "@/features/bookmarks/queries";
import { FILES_KEY } from "@/features/files/queries";
import { reloadFolders } from "@/features/groups/group-queries";
import { NOTES_KEY } from "@/features/notes/queries";
import { TASKS_KEY } from "@/features/tasks/queries";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import type { TrashedItem } from "./queries";

type TrashKind = {
    kind: ItemKind;
    restore: (id: string) => Promise<unknown>;
    /** Where the item is after a restore. */
    addressOf: (id: string) => string;
    /** Loads everything again that shows items of this kind. */
    reload: (queryClient: QueryClient) => void;
};

/** What is different for each kind of item. A new kind with a trash only needs a new entry. */
export const trashKinds: Record<TrashedItem["kind"], TrashKind> = {
    NOTE: {
        kind: "note",
        restore: (noteId) =>
            api.post(withIds("/notes/{noteId}/restore", { noteId })),
        addressOf: (noteId) => `/notes/${noteId}`,
        reload: (queryClient) => {
            void queryClient.invalidateQueries({ queryKey: NOTES_KEY });
            void reloadFolders(queryClient, "noteFolder");
        },
    },
    TASK: {
        kind: "task",
        restore: (taskId) =>
            api.post(withIds("/tasks/{taskId}/restore", { taskId })),
        addressOf: (taskId) => `/tasks/${taskId}`,
        reload: (queryClient) =>
            void queryClient.invalidateQueries({ queryKey: TASKS_KEY }),
    },
    BOOKMARK: {
        kind: "bookmark",
        restore: (bookmarkId) =>
            api.post(
                withIds("/bookmarks/{bookmarkId}/restore", { bookmarkId }),
            ),
        // A bookmark has no page of its own.
        addressOf: () => "/bookmarks",
        reload: (queryClient) => {
            void queryClient.invalidateQueries({ queryKey: BOOKMARKS_KEY });
            void reloadFolders(queryClient, "bookmarkFolder");
        },
    },
    FILE: {
        kind: "file",
        restore: (fileId) =>
            api.post(withIds("/files/{fileId}/restore", { fileId })),
        addressOf: (fileId) => `/files/${fileId}`,
        // Also the space, because files in the trash still use it.
        reload: (queryClient) =>
            void queryClient.invalidateQueries({ queryKey: FILES_KEY }),
    },
};
