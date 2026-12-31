import { useMutation, useQueryClient } from "@tanstack/react-query";
import { MY_PROFILE_KEY } from "@/features/public-profile/queries";
import { api, type ApiError } from "@/lib/api-client";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import type {
    NewRules,
    RuleChanges,
    Share,
    ShareActions,
    SharePath,
} from "./share";

type Listeners = {
    /** The link after each change, or null when it is gone. */
    onShare: (share: Share | null) => void;
    onError: (error: ApiError) => void;
};

/** For something that also exists without a link, such as a note. */
export function useShareActions(
    path: SharePath,
    { onShare, onError }: Listeners,
): ShareActions {
    const queryClient = useQueryClient();

    // The rules can have a password, so nothing remembers them.
    const create = useMutation<Share, ApiError, NewRules>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (rules) => api.post(path, rules),
        onSuccess: onShare,
        onError,
    });

    const change = useMutation<Share, ApiError, RuleChanges>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (changes) => api.patch(path, changes),
        onSuccess: onShare,
        onError,
    });

    const remove = useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(path),
        onSuccess: () => {
            onShare(null);
            // Without its link, the thing also leaves the public profile. A new link does not bring it back.
            void queryClient.invalidateQueries({ queryKey: MY_PROFILE_KEY });
        },
        onError,
    });

    return {
        create: create.mutateAsync,
        change: change.mutateAsync,
        remove: remove.mutateAsync,
    };
}
