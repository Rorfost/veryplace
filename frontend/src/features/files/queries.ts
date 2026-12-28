import {
    type InfiniteData,
    useInfiniteQuery,
    useQuery,
} from "@tanstack/react-query";
import { toItemKey } from "@/features/sharing/owner/use-item-cache";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";

/** A file that is in VeryPlace. "File" is the name of the browser for one on the device. */
export type SavedFile = ApiAnswer<"get", "/files/{fileId}">;

/** The link to a file, with its rules and its number of downloads. */
export type FileShare = NonNullable<SavedFile["share"]>;

type Files = ApiAnswer<"get", "/files">;

export type FileStorage = ApiAnswer<"get", "/file-storage">;

/** Every request about the files of the user starts with it. */
export const FILES_KEY = ["files"];

export const fileKey = (fileId: string) => toItemKey(FILES_KEY, fileId);

/** The newest first. They come in pages. */
export function useFiles() {
    return useInfiniteQuery<
        Files,
        ApiError,
        InfiniteData<Files>,
        string[],
        string | null
    >({
        queryKey: [...FILES_KEY, "list"],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/files", { signal, query: cursor ? { cursor } : {} }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });
}

export function useFile(fileId: string) {
    return useQuery<SavedFile, ApiError>({
        queryKey: fileKey(fileId),
        queryFn: ({ signal }) =>
            api.get(withIds("/files/{fileId}", { fileId }), { signal }),
    });
}

/** How much space the files of the user need, and if files are on. */
export function useFileStorage() {
    return useQuery<FileStorage, ApiError>({
        queryKey: [...FILES_KEY, "storage"],
        queryFn: ({ signal }) => api.get("/file-storage", { signal }),
    });
}
