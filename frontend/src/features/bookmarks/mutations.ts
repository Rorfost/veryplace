import {
    type InfiniteData,
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { reloadFolders } from "@/features/groups/group-queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { DASHBOARD_KEY } from "@/lib/query-client";
import { type Bookmark, type Bookmarks, BOOKMARKS_KEY } from "./queries";

export type NewBookmark = Pick<Bookmark, "url" | "tagIds"> & {
    folderId?: string;
};

export type BookmarkChange = Pick<
    Bookmark,
    "url" | "title" | "description" | "folderId" | "tagIds"
>;

/** Only the backend knows which lists have the bookmark now. */
function reload(queryClient: QueryClient) {
    void queryClient.invalidateQueries({ queryKey: BOOKMARKS_KEY });
    void queryClient.invalidateQueries({ queryKey: DASHBOARD_KEY });
    void reloadFolders(queryClient, "bookmarkFolder");
}

/** "isNew" is false when the user has this website already. */
export function useSaveBookmark() {
    const queryClient = useQueryClient();

    return useMutation<ApiAnswer<"post", "/bookmarks">, ApiError, NewBookmark>({
        mutationFn: (bookmark) => api.post("/bookmarks", bookmark),
        onSuccess: () => reload(queryClient),
    });
}

export function useChangeBookmark(bookmarkId: string) {
    const queryClient = useQueryClient();

    return useMutation<Bookmark, ApiError, BookmarkChange>({
        mutationFn: (change) =>
            api.patch(
                withIds("/bookmarks/{bookmarkId}", { bookmarkId }),
                change,
            ),
        onSuccess: (bookmark) => {
            changeLists(queryClient, (items) =>
                items.map((item) =>
                    item.id === bookmark.id ? bookmark : item,
                ),
            );
            reload(queryClient);
        },
    });
}

/** The bookmark goes to the trash. "useRestoreBookmark" brings it back. */
export function useDeleteBookmark(bookmarkId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () =>
            api.delete(withIds("/bookmarks/{bookmarkId}", { bookmarkId })),
        onSuccess: () => {
            changeLists(queryClient, (items) =>
                items.filter(({ id }) => id !== bookmarkId),
            );
            reload(queryClient);
        },
    });
}

export function useRestoreBookmark(bookmarkId: string) {
    const queryClient = useQueryClient();

    return useMutation<Bookmark, ApiError, void>({
        mutationFn: () =>
            api.post(
                withIds("/bookmarks/{bookmarkId}/restore", { bookmarkId }),
            ),
        onSuccess: () => reload(queryClient),
    });
}

/** Shows a change at once, before the lists load again. */
function changeLists(
    queryClient: QueryClient,
    change: (items: Bookmark[]) => Bookmark[],
) {
    queryClient.setQueriesData<InfiniteData<Bookmarks>>(
        { queryKey: BOOKMARKS_KEY },
        (list) =>
            list && {
                ...list,
                pages: list.pages.map((page) => ({
                    ...page,
                    items: change(page.items),
                })),
            },
    );
}
