import { useMutation } from "@tanstack/react-query";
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

/** For something that also exists without a link: a file or a note. */
export function useShareActions(
    path: SharePath,
    { onShare, onError }: Listeners,
): ShareActions {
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
        onSuccess: () => onShare(null),
        onError,
    });

    return {
        create: create.mutateAsync,
        change: change.mutateAsync,
        remove: remove.mutateAsync,
    };
}
