import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { COMMUNITY_KEY } from "./queries";

/** Follows a person, or stops it. */
export function sendFollowPerson(
    username: string,
    follows: boolean,
): Promise<void> {
    const path = withIds("/profiles/{username}/follow", { username });

    return follows ? api.put(path) : api.delete(path);
}

/** Says thank you for a public collection, or takes it back. */
export function sendThanks(
    collectionId: string,
    thanks: boolean,
): Promise<void> {
    const path = withIds("/public-collections/{collectionId}/thanks", {
        collectionId,
    });

    return thanks ? api.put(path) : api.delete(path);
}

/** The same collection or person can be in many lists, so all of them load again. */
function useCommunityChange<Variables>(
    send: (variables: Variables) => Promise<void>,
) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, Variables>({
        mutationFn: send,
        // The button waits for the new numbers, so it does not jump back for a moment.
        onSettled: () =>
            queryClient.invalidateQueries({ queryKey: COMMUNITY_KEY }),
    });
}

export const useFollowPerson = (username: string) =>
    useCommunityChange((follows: boolean) =>
        sendFollowPerson(username, follows),
    );

export const useThank = (collectionId: string) =>
    useCommunityChange((thanks: boolean) => sendThanks(collectionId, thanks));

export const useRemoveFollower = () =>
    useCommunityChange((followerId: string): Promise<void> =>
        api.delete(withIds("/my-followers/{followerId}", { followerId })),
    );
