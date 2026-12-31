import {
    type InfiniteData,
    type QueryClient,
    useInfiniteQuery,
    useQuery,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";

/** Who can open one of my things. */
export type ThingAccess = ApiAnswer<"get", "/access/{kind}/{itemId}">;

export type PersonWithAccess = ThingAccess["people"][number];

/** What the owner can give to somebody. */
export type GivenRight = "VIEW" | "ADD" | "EDIT";

/** Only these can be shared with people. Everything else can go into a collection. */
export type AccessKind = "COLLECTION" | "NOTE" | "FILE";

export type OwnThing = { kind: AccessKind; itemId: string };

export type SharedWithMe = ApiAnswer<"get", "/shared-with-me">;

export type ThingOfSomebody = SharedWithMe["items"][number];

export type SharedByMe = ApiAnswer<"get", "/shared-by-me">;

/** Only the kinds that can be shared with people. */
export type OpenThing = SharedByMe["items"][number] & { kind: AccessKind };

export type BlockedPerson = ApiAnswer<
    "get",
    "/blocked-people"
>["people"][number];

const ACCESS_KEY = ["access"];

export const thingAccessKey = ({ kind, itemId }: OwnThing) => [
    ...ACCESS_KEY,
    kind,
    itemId,
];

export const SHARED_WITH_ME_KEY = ["shared-with-me"];

const NEW_COUNT_KEY = [...SHARED_WITH_ME_KEY, "new"];

export const SHARED_BY_ME_KEY = ["shared-by-me"];

export const BLOCKED_PEOPLE_KEY = ["blocked-people"];

export function useThingAccess(thing: OwnThing) {
    return useQuery<ThingAccess, ApiError>({
        queryKey: thingAccessKey(thing),
        queryFn: ({ signal }) =>
            api.get(withIds("/access/{kind}/{itemId}", thing), { signal }),
    });
}

/** The owner and everybody in the list, for somebody who can edit the thing. */
export function useOthers(thing: OwnThing) {
    return useQuery<
        ApiAnswer<"get", "/access/{kind}/{itemId}/others">,
        ApiError
    >({
        queryKey: [...thingAccessKey(thing), "others"],
        queryFn: ({ signal }) =>
            api.get(withIds("/access/{kind}/{itemId}/others", thing), {
                signal,
            }),
    });
}

/** True when somebody in the list can open it now. False as long as the browser does not know it. */
export const isOpenForPeople = (access: ThingAccess | undefined) =>
    access !== undefined && !access.isClosed && access.people.length > 0;

/** The same, for a thing that is or was on the page. */
export const wasOpenForPeople = (queryClient: QueryClient, thing: OwnThing) =>
    isOpenForPeople(
        queryClient.getQueryData<ThingAccess>(thingAccessKey(thing)),
    );

/** The newest first. They come in pages. */
export function useSharedWithMe() {
    return useInfiniteQuery<
        SharedWithMe,
        ApiError,
        InfiniteData<SharedWithMe>,
        readonly unknown[],
        string | null
    >({
        queryKey: [...SHARED_WITH_ME_KEY, "list"],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/shared-with-me", {
                signal,
                query: { ...(cursor && { cursor }) },
            }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });
}

/** For the menu. It asks again when the user comes back to the window. */
export function useNewSharedCount() {
    const { data } = useQuery<number, ApiError>({
        queryKey: NEW_COUNT_KEY,
        queryFn: async ({ signal }) =>
            (await api.get("/shared-with-me/new", { signal })).count,
        // Every page has the menu, so not each of them needs a new answer.
        staleTime: 60_000,
    });

    return data ?? 0;
}

/** Everything of the user that somebody else can open. */
export function useSharedByMe() {
    return useQuery<SharedByMe, ApiError>({
        queryKey: SHARED_BY_ME_KEY,
        queryFn: ({ signal }) => api.get("/shared-by-me", { signal }),
    });
}

export function useBlockedPeople() {
    return useQuery<BlockedPerson[], ApiError>({
        queryKey: BLOCKED_PEOPLE_KEY,
        queryFn: async ({ signal }) =>
            (await api.get("/blocked-people", { signal })).people,
    });
}
