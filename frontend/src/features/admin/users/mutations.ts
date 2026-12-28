import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import type { components } from "@/lib/api-types";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { HISTORY_KEY } from "../history/queries";
import { useInboxCache } from "../inbox/use-inbox-cache";
import { type UserDetails, userEventsKey, USERS_KEY } from "./queries";

type NewUserAction = components["schemas"]["CreateUserActionRequest"];

/** Changes the account of a user. The answer is how the account is now, and empty when it is gone for good. */
export function useChangeUser(userId: string) {
    const queryClient = useQueryClient();
    const cache = useInboxCache(USERS_KEY, userId);

    return useMutation<UserDetails | undefined, ApiError, NewUserAction>({
        mutationFn: (action) =>
            api.post(
                withIds("/admin/users/{userId}/actions", { userId }),
                action,
            ),
        gcTime: FORGET_AT_ONCE,
        onSuccess: (user) => {
            void queryClient.invalidateQueries({ queryKey: HISTORY_KEY });

            if (!user) {
                cache.refreshLists();
                return;
            }

            cache.showSaved(user);

            // The page also shows them, and the action is a new entry in them.
            void queryClient.invalidateQueries({
                queryKey: userEventsKey(userId),
            });
        },
        onError: cache.checkAfter,
    });
}
