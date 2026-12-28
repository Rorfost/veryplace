import { useQueryClient } from "@tanstack/react-query";
import type { ApiError } from "@/lib/api-client";
import { DASHBOARD_KEY } from "@/lib/query-client";

/** The key of one item. The key of its list starts with the same "itemsKey", such as ["links"]. */
export const toItemKey = (itemsKey: string[], id: string) => [
    ...itemsKey,
    "one",
    id,
];

/** Keeps the page of an item and its list up to date after a change. */
export function useItemCache<Item extends { id: string }>(itemsKey: string[]) {
    const queryClient = useQueryClient();

    return {
        showSaved: (item: Item) => {
            queryClient.setQueryData(toItemKey(itemsKey, item.id), item);

            void queryClient.invalidateQueries({
                queryKey: [...itemsKey, "list"],
            });
            void queryClient.invalidateQueries({ queryKey: DASHBOARD_KEY });
        },

        /** Finds out what happened when a change did not work. */
        checkAfter: ({ status }: ApiError) => {
            // VeryPlace blocked it, or the user deleted it in another tab.
            if (status === 403 || status === 404) {
                void queryClient.invalidateQueries({ queryKey: itemsKey });
            }
        },

        forget: (id: string) =>
            queryClient.invalidateQueries({
                queryKey: itemsKey,
                // Its page is still open for a moment, and must not ask for an item that is gone.
                predicate: ({ queryKey }) => !queryKey.includes(id),
            }),
    };
}
