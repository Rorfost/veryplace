import { useMutation } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { useInboxCache } from "../inbox/use-inbox-cache";
import type { WorkStatus } from "../inbox/work-status";
import { FEEDBACK_KEY, type MessageDetails } from "./queries";

/** Says how far the admin is with a message. */
export function useChangeStatus(feedbackId: string) {
    const cache = useInboxCache(FEEDBACK_KEY, feedbackId);

    return useMutation<MessageDetails, ApiError, WorkStatus>({
        // The arrow keys can choose two in a moment. They go one after the other, so the last one counts.
        scope: { id: `feedback-status-${feedbackId}` },
        mutationFn: (status) =>
            api.patch(withIds("/admin/feedback/{feedbackId}", { feedbackId }), {
                status,
            }),
        onSuccess: cache.showSaved,
        onError: cache.checkAfter,
    });
}
