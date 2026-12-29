import {
    type InfiniteData,
    keepPreviousData,
    useInfiniteQuery,
    useQuery,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { toItemKey } from "../owner/use-item-cache";

export type Link = ApiAnswer<"get", "/links/{linkId}">;

type Links = ApiAnswer<"get", "/links">;

/** For the share box, which knows the link of everything as "url". */
export const toShare = (link: Link) => ({ ...link, url: link.shortUrl });

export type LinkFilter = {
    /** A part of the address, the name or the code. */
    search: string;
    /** "stopped" links do not open, for example because they expired. */
    show: "all" | "working" | "stopped";
};

/** Every request about the links of the user starts with it. */
export const LINKS_KEY = ["links"];

export const linkKey = (linkId: string) => toItemKey(LINKS_KEY, linkId);

/** The newest first. They come in pages. */
export function useLinks({ search, show }: LinkFilter) {
    const filter = {
        ...(search && { search }),
        ...(show !== "all" && { working: String(show === "working") }),
    };

    return useInfiniteQuery<
        Links,
        ApiError,
        InfiniteData<Links>,
        unknown[],
        string | null
    >({
        queryKey: [...LINKS_KEY, "list", filter],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/links", {
                signal,
                query: { ...filter, ...(cursor && { cursor }) },
            }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
        // The old rows stay until the new ones are here, so the page does not jump.
        placeholderData: keepPreviousData,
    });
}

export function useLink(linkId: string) {
    return useQuery<Link, ApiError>({
        queryKey: linkKey(linkId),
        queryFn: ({ signal }) =>
            api.get(withIds("/links/{linkId}", { linkId }), { signal }),
    });
}
