import {
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { reloadCollections } from "@/features/collections/mutations";
import { FILES_KEY } from "@/features/files/queries";
import { NOTES_KEY } from "@/features/notes/queries";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import {
    BLOCKED_PEOPLE_KEY,
    type GivenRight,
    type OwnThing,
    SHARED_BY_ME_KEY,
    SHARED_WITH_ME_KEY,
    thingAccessKey,
} from "./queries";

/** The lists say if a thing is shared, so they change too. */
function reloadAccess(queryClient: QueryClient, thing: OwnThing) {
    void queryClient.invalidateQueries({ queryKey: SHARED_BY_ME_KEY });
    void queryClient.invalidateQueries({ queryKey: NOTES_KEY });
    void reloadCollections(queryClient);

    return queryClient.invalidateQueries({ queryKey: thingAccessKey(thing) });
}

export type NewPerson = ({ username: string } | { email: string }) & {
    right: GivenRight;
};

type RemovedPerson = {
    personId: string;
    /** Only in a collection: what this person added goes to the trash too. */
    deletesAdded?: boolean;
};

/** What the owner can do with the people of one thing. */
export function usePeople(thing: OwnThing) {
    const queryClient = useQueryClient();
    // The list is right again before a button stops waiting.
    const onSettled = () => reloadAccess(queryClient, thing);

    const add = useMutation<void, ApiError, NewPerson>({
        mutationFn: (person) =>
            api.post(withIds("/access/{kind}/{itemId}/people", thing), person),
        onSettled,
    });

    const change = useMutation<
        void,
        ApiError,
        { personId: string; right: GivenRight }
    >({
        mutationFn: ({ personId, right }) =>
            api.patch(
                withIds("/access/{kind}/{itemId}/people/{personId}", {
                    ...thing,
                    personId,
                }),
                { right },
            ),
        onSettled,
    });

    const remove = useMutation<void, ApiError, RemovedPerson>({
        mutationFn: async ({ personId, deletesAdded }) => {
            // The access first, because it matters most.
            await api.delete(
                withIds("/access/{kind}/{itemId}/people/{personId}", {
                    ...thing,
                    personId,
                }),
            );

            if (deletesAdded) {
                await api.delete(
                    withIds(
                        "/collections/{collectionId}/people/{personId}/things",
                        { collectionId: thing.itemId, personId },
                    ),
                );
            }
        },
        onSettled,
    });

    const bringBack = useMutation<void, ApiError, string>({
        mutationFn: (personId) =>
            api.post(
                withIds("/access/{kind}/{itemId}/people/{personId}/restore", {
                    ...thing,
                    personId,
                }),
            ),
        onSettled,
    });

    return { add, change, remove, bringBack };
}

/** If everybody who can open the thing can save an own copy of it. */
export function useAllowCopies(thing: OwnThing) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, boolean>({
        mutationFn: (canBeCopied) =>
            api.patch(withIds("/access/{kind}/{itemId}", thing), {
                canBeCopied,
            }),
        onSettled: () => reloadAccess(queryClient, thing),
    });
}

/** Closes a thing for everybody else, or opens it again for the same people. */
export function useCloseForOthers() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, OwnThing & { isClosed: boolean }>({
        mutationFn: ({ kind, itemId, isClosed }) => {
            const path = withIds("/shared-by-me/{kind}/{itemId}/closed", {
                kind,
                itemId,
            });

            return isClosed ? api.put(path) : api.delete(path);
        },
        onSettled: (_data, _error, { kind, itemId }) => {
            // The link of the thing opens and closes too.
            void queryClient.invalidateQueries({ queryKey: FILES_KEY });

            return reloadAccess(queryClient, { kind, itemId });
        },
    });
}

/** What the user can do with something that another person shares. The ID is the place in the list. */
export function useThingsOfOthers() {
    const queryClient = useQueryClient();
    const onSettled = () => {
        void queryClient.invalidateQueries({ queryKey: BLOCKED_PEOPLE_KEY });

        return queryClient.invalidateQueries({ queryKey: SHARED_WITH_ME_KEY });
    };

    const remove = useMutation<void, ApiError, string>({
        mutationFn: (sharedId) =>
            api.delete(withIds("/shared-with-me/{sharedId}", { sharedId })),
        onSettled,
    });

    const bringBack = useMutation<void, ApiError, string>({
        mutationFn: (sharedId) =>
            api.post(
                withIds("/shared-with-me/{sharedId}/restore", { sharedId }),
            ),
        onSettled,
    });

    const blockOwner = useMutation<void, ApiError, string>({
        mutationFn: (sharedId) =>
            api.post(withIds("/shared-with-me/{sharedId}/block", { sharedId })),
        onSettled,
    });

    const unblock = useMutation<void, ApiError, string>({
        mutationFn: (blockId) =>
            api.delete(withIds("/blocked-people/{blockId}", { blockId })),
        onSettled,
    });

    return { remove, bringBack, blockOwner, unblock };
}
