import {
    type InfiniteData,
    keepPreviousData,
    useInfiniteQuery,
    useQuery,
} from "@tanstack/react-query";
import { withVisit } from "@/features/sharing/visitor/collection/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";

type CollectionPage = ApiAnswer<"get", "/public-collections">;

/** A collection that its owner published, as everybody sees it. */
export type PublicCollection = CollectionPage["collections"][number];

type PeoplePage = ApiAnswer<"get", "/my-followers">;

/** Somebody who follows the user, or the other way round. */
export type FollowPerson = PeoplePage["people"][number];

export type PersonNumbers = ApiAnswer<"get", "/profiles/{username}/community">;

/** "FOLLOWED" are the collections of people who the user follows. */
export type DiscoverTab = "NEWEST" | "POPULAR" | "FOLLOWED";

/** Every request about public collections, followers and thanks starts with it. */
export const COMMUNITY_KEY = ["community"];

export type PublicFilter = {
    tab: DiscoverTab;
    /** Words, or a username. */
    search?: string;
    /** Only the collections of this user. */
    author?: string;
};

/** They come in pages. */
export const usePublicCollections = ({ tab, search, author }: PublicFilter) =>
    useInfiniteQuery<
        CollectionPage,
        ApiError,
        InfiniteData<CollectionPage>,
        readonly unknown[],
        string | null
    >({
        queryKey: [...COMMUNITY_KEY, "collections", { tab, search, author }],
        queryFn: ({ pageParam, signal }) => {
            const cursor = pageParam ? { cursor: pageParam } : {};

            return tab === "FOLLOWED"
                ? api.get("/followed-collections", { signal, query: cursor })
                : api.get("/public-collections", {
                      signal,
                      query: {
                          order: tab,
                          ...(search && { search }),
                          ...(author && { author }),
                          ...cursor,
                      },
                  });
        },
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
        placeholderData: keepPreviousData,
    });

/** How many public collections, followers and followed people somebody has. */
export const usePersonNumbers = (username: string) =>
    useQuery<PersonNumbers, ApiError>({
        queryKey: [...COMMUNITY_KEY, "person", username],
        queryFn: ({ signal }) =>
            api.get(withIds("/profiles/{username}/community", { username }), {
                signal,
            }),
    });

/** What everybody knows about a collection that somebody opened with its link. */
export const useVisitedCollection = (visitKey: string) =>
    useQuery<ApiAnswer<"get", "/shared-collection/community">, ApiError>({
        queryKey: [...COMMUNITY_KEY, "visit", visitKey],
        queryFn: ({ signal }) =>
            api.get("/shared-collection/community", {
                signal,
                headers: withVisit(visitKey),
            }),
    });

/** "followers" follow the user, and "following" are the people who the user follows. */
export type PeopleList = "followers" | "following";

/** The newest first. They come in pages. */
export const usePeople = (list: PeopleList) =>
    useInfiniteQuery<
        PeoplePage,
        ApiError,
        InfiniteData<PeoplePage>,
        readonly unknown[],
        string | null
    >({
        queryKey: [...COMMUNITY_KEY, "people", list],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get(
                list === "followers" ? "/my-followers" : "/followed-people",
                { signal, query: { ...(cursor && { cursor }) } },
            ),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });
