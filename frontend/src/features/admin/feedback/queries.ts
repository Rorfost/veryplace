import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { usePages } from "../inbox/use-pages";
import type { WorkStatus } from "../inbox/work-status";

/** A message, and the user who sent it. */
export type MessageDetails = ApiAnswer<"get", "/admin/feedback/{feedbackId}">;

/** What a user told us. */
export type FeedbackMessage = MessageDetails["message"];

export type FeedbackFilter = {
    status: WorkStatus;
    kind: FeedbackMessage["kind"] | "ALL";
};

/** Every request about the messages starts with it. */
export const FEEDBACK_KEY = ["admin", "feedback"];

export function useFeedback({ status, kind }: FeedbackFilter) {
    const filter = { status, ...(kind !== "ALL" && { kind }) };

    return usePages([...FEEDBACK_KEY, "list", filter], ({ signal, cursor }) =>
        api.get("/admin/feedback", { signal, query: { ...filter, ...cursor } }),
    );
}

export function useMessage(feedbackId: string) {
    return useQuery<MessageDetails, ApiError>({
        queryKey: [...FEEDBACK_KEY, "one", feedbackId],
        queryFn: ({ signal }) =>
            api.get(withIds("/admin/feedback/{feedbackId}", { feedbackId }), {
                signal,
            }),
    });
}

/** Where the browser gets the picture of a message. */
export const pictureAddress = (feedbackId: string) =>
    `/api/v1${withIds("/admin/feedback/{feedbackId}/screenshot", { feedbackId })}`;
