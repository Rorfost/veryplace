import {
    type InfiniteData,
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { putInto, reloadCollections } from "@/features/collections/mutations";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { DASHBOARD_KEY } from "@/lib/query-client";
import { type Bookmark, type Bookmarks, BOOKMARKS_KEY } from "./queries";

export type NewBookmark = Pick<Bookmark, "url" | "tagIds"> & {
    /** Where it goes too. */
    collectionId?: string;
};

export type BookmarkChange = Pick<Bookmark, "title" | "description"> &
    Partial<Pick<Bookmark, "url" | "tagIds">>;

/** Only the backend knows which lists have the bookmark now. */
function reload(queryClient: QueryClient) {
    void queryClient.invalidateQueries({ queryKey: DASHBOARD_KEY });
    // Also the lists of bookmarks.
    void reloadCollections(queryClient);
}

/** "isNew" is false when the user has this website already. */
export function useSaveBookmark() {
    const queryClient = useQueryClient();

    return useMutation<ApiAnswer<"post", "/bookmarks">, ApiError, NewBookmark>({
        mutationFn: async ({ collectionId, ...bookmark }) => {
            const answer = await api.post("/bookmarks", bookmark);

            if (collectionId) {
                await putInto(collectionId, [
                    { kind: "BOOKMARK", id: answer.bookmark.id },
                ]);
            }

            return answer;
        },
        // Also after a problem with the collection, because the bookmark is saved then.
        onSettled: () => reload(queryClient),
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
