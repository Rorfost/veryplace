import { useMutation } from "@tanstack/react-query";
import { api, ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import type { FeedbackValues } from "./schemas";

type NewFeedback = FeedbackValues & {
    /** Where the user is. Our backend never saves what comes after "?" or "#". */
    page: string;
    picture?: File;
};

type SentFeedback = {
    /** The message arrived, but the picture did not. */
    pictureError?: ApiError;
};

/** The message goes first, so a problem with the picture never stops it. */
export function useSendFeedback() {
    return useMutation<SentFeedback, ApiError, NewFeedback>({
        mutationFn: async ({ picture, ...message }) => {
            const { id } = await api.post("/feedback", {
                ...message,
                windowWidth: window.innerWidth,
                windowHeight: window.innerHeight,
            });

            if (!picture) {
                return {};
            }

            try {
                await api.upload(
                    withIds("/feedback/{feedbackId}/screenshot", {
                        feedbackId: id,
                    }),
                    picture,
                );
            } catch (error) {
                if (error instanceof ApiError) {
                    return { pictureError: error };
                }

                throw error;
            }

            return {};
        },
    });
}
