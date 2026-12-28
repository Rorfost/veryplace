import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { DASHBOARD_KEY, FORGET_AT_ONCE } from "@/lib/query-client";
import { LINKS_KEY } from "../links/queries";
import { TEXTS_KEY } from "../texts/queries";
import {
    forgetGuestItems,
    type GuestItem,
    rememberGuestItem,
} from "./guest-items";
import { type GuestShareValues, toKind, toLabel } from "./schemas";

export function useShareAsGuest() {
    return useMutation<GuestItem, ApiError, GuestShareValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: share,
        // Here and not in the form, so it also happens when the visitor opens another page meanwhile.
        onSuccess: rememberGuestItem,
    });
}

async function share(values: GuestShareValues): Promise<GuestItem> {
    const { content } = values;
    const kind = toKind(values);
    const name = values.name || undefined;
    const label = toLabel(values);

    if (kind === "LINK") {
        const link = await api.post("/guest-links", {
            targetUrl: content,
            name,
        });

        return { ...link, kind: "link", label };
    }

    const text = await api.post("/guest-texts", {
        content,
        format: kind,
        name,
    });

    return { ...text, kind: "text", label };
}

export function useDeleteGuestItem({ id, key }: GuestItem) {
    return useMutation<void, ApiError, void>({
        mutationFn: async () => {
            try {
                await api.delete(
                    withIds("/guest-items/{itemId}", { itemId: id }),
                    { headers: { "X-Item-Key": key } },
                );
            } catch (error) {
                // It is gone already, and this is what the visitor wanted.
                if ((error as ApiError).status !== 404) {
                    throw error;
                }
            }
        },
        onSuccess: () => forgetGuestItems([id]),
    });
}

/** After the login. Moves the items into the account, and returns how many still existed. */
export function useKeepGuestItems() {
    const queryClient = useQueryClient();

    return useMutation<number, ApiError, GuestItem[]>({
        mutationFn: async (items) => {
            const { keptIds } = await api.post("/accounts/me/guest-items", {
                items: items.map(({ id, key }) => ({ id, key })),
            });

            return keptIds.length;
        },
        onSuccess: (_, items) => {
            // Also the ones that do not exist any more.
            forgetGuestItems(items.map(({ id }) => id));

            void queryClient.invalidateQueries({ queryKey: LINKS_KEY });
            void queryClient.invalidateQueries({ queryKey: TEXTS_KEY });
            void queryClient.invalidateQueries({ queryKey: DASHBOARD_KEY });
        },
    });
}
