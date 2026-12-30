import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer, BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { withVisit } from "../collection/queries";
import { getBrowserKey } from "./browser-key";

/** What somebody sees who can only add things. */
export type CollectingPage = ApiAnswer<"get", "/collecting">;

export type SentThing = CollectingPage["mine"][number];

export type NewThing = BodyAndOptions<"post", "/collecting/things", never>[0];

const collectingPageKey = (visitKey: string) => ["collecting", visitKey];

const headersOf = (visitKey: string) => ({
    ...withVisit(visitKey),
    "X-Browser-Key": getBrowserKey(),
});

export const useCollectingPage = (visitKey: string) =>
    useQuery<CollectingPage, ApiError>({
        queryKey: collectingPageKey(visitKey),
        queryFn: ({ signal }) =>
            api.get("/collecting", { signal, headers: headersOf(visitKey) }),
    });

type SentFile = {
    file: File;
    senderName?: string;
    onProgress: (sent: number) => void;
};

export function useSending(visitKey: string) {
    const queryClient = useQueryClient();
    const onSettled = () =>
        queryClient.invalidateQueries({
            queryKey: collectingPageKey(visitKey),
        });

    const send = useMutation<void, ApiError, NewThing>({
        mutationFn: (thing) =>
            api.post("/collecting/things", thing, {
                headers: headersOf(visitKey),
            }),
        onSettled,
    });

    const sendFile = useMutation<void, ApiError, SentFile>({
        mutationFn: ({ file, senderName, onProgress }) =>
            api.upload("/collecting/files", file, {
                headers: headersOf(visitKey),
                fields: senderName ? { senderName } : {},
                onProgress,
            }),
        onSettled,
    });

    const takeBack = useMutation<void, ApiError, string>({
        mutationFn: (sentThingId) =>
            api.delete(
                withIds("/collecting/things/{sentThingId}", { sentThingId }),
                { headers: headersOf(visitKey) },
            ),
        onSettled,
    });

    return { send, sendFile, takeBack };
}
