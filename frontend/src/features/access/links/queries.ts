import {
    type QueryClient,
    useMutation,
    useQuery,
    useQueryClient,
} from "@tanstack/react-query";
import { COLLECTIONS_KEY } from "@/features/collections/queries";
import { FILES_KEY } from "@/features/files/queries";
import { NOTES_KEY } from "@/features/notes/queries";
import type { ShareInBox } from "@/features/sharing/box/share";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer, BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { type OwnThing, SHARED_BY_ME_KEY, thingAccessKey } from "../queries";

export type ThingLinks = ApiAnswer<"get", "/thing-links/{kind}/{itemId}">;

export type ThingLink = ThingLinks["links"][number];

type NewLink = BodyAndOptions<"post", "/thing-links/{kind}/{itemId}", never>[0];

type LinkChanges = BodyAndOptions<
    "patch",
    "/thing-links/{kind}/{itemId}/{linkId}",
    never
>[0];

export const thingLinksKey = (thing: OwnThing) => [
    ...thingAccessKey(thing),
    "links",
];

/** All links to one thing. The one of the share box is first. */
export function useThingLinks(thing: OwnThing, isNeeded: boolean) {
    return useQuery<ThingLinks, ApiError>({
        queryKey: thingLinksKey(thing),
        queryFn: ({ signal }) =>
            api.get(withIds("/thing-links/{kind}/{itemId}", thing), { signal }),
        enabled: isNeeded,
    });
}

const opensNow = ({ role, share }: ThingLink) =>
    role === "EXTRA" && share.status === "ACTIVE";

/**
 * True when the thing opens with one of its links. The page knows the one of the share box, and asks
 * for the others only when that one does not work.
 */
export function useHasOpenLink(thing: OwnThing, share: ShareInBox | null) {
    const isMainOpen = share?.status === "ACTIVE";
    const links = useThingLinks(thing, share !== null && !isMainOpen);

    return (
        isMainOpen ||
        (share !== null && (links.data?.links.some(opensNow) ?? false))
    );
}

/** Also the pages and lists that show the link of the share box, because another one can take its place. */
export async function reloadLinks(queryClient: QueryClient, thing: OwnThing) {
    void queryClient.invalidateQueries({ queryKey: SHARED_BY_ME_KEY });
    void queryClient.invalidateQueries({ queryKey: NOTES_KEY });
    void queryClient.invalidateQueries({ queryKey: FILES_KEY });
    void queryClient.invalidateQueries({ queryKey: COLLECTIONS_KEY });

    await queryClient.invalidateQueries({ queryKey: thingLinksKey(thing) });
}

/** What the owner can do with the links of one thing. */
export function useLinkChanges(thing: OwnThing) {
    const queryClient = useQueryClient();
    // The list is right again before a button stops waiting.
    const onSettled = () => reloadLinks(queryClient, thing);

    // The rules can have a password, so nothing remembers them.
    const add = useMutation<ThingLink, ApiError, NewLink>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (link) =>
            api.post(withIds("/thing-links/{kind}/{itemId}", thing), link),
        onSettled,
    });

    const change = useMutation<
        ThingLink,
        ApiError,
        { linkId: string; changes: LinkChanges }
    >({
        gcTime: FORGET_AT_ONCE,
        mutationFn: ({ linkId, changes }) =>
            api.patch(
                withIds("/thing-links/{kind}/{itemId}/{linkId}", {
                    ...thing,
                    linkId,
                }),
                changes,
            ),
        onSettled,
    });

    const remove = useMutation<void, ApiError, string>({
        mutationFn: (linkId) =>
            api.delete(
                withIds("/thing-links/{kind}/{itemId}/{linkId}", {
                    ...thing,
                    linkId,
                }),
            ),
        onSettled,
    });

    const turnOffAll = useMutation<void, ApiError, void>({
        mutationFn: () =>
            api.post(withIds("/thing-links/{kind}/{itemId}/turn-off", thing)),
        onSettled,
    });

    return { add, change, remove, turnOffAll };
}
