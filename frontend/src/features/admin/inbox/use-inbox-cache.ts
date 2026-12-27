import { useQueryClient } from "@tanstack/react-query";
import { toast } from "@/components/ui/toast";
import type { ApiError } from "@/lib/api-client";
import { OVERVIEW_KEY } from "../overview/queries";

/** Keeps a page, its list and the numbers of the start page up to date after a change. */
export function useInboxCache(inboxKey: string[], id: string) {
    const queryClient = useQueryClient();

    return {
        showSaved: (saved: unknown) => {
            queryClient.setQueryData([...inboxKey, "one", id], saved);

            void queryClient.invalidateQueries({
                queryKey: [...inboxKey, "list"],
            });
            void queryClient.invalidateQueries({ queryKey: OVERVIEW_KEY });
        },

        /** The page was too old for the change, so it must show how things are now. */
        checkAfter: ({ status, message }: ApiError) => {
            if (status === 404 || status === 409) {
                // The button can be gone now, together with its own message.
                toast.add({ type: "warning", title: message });
                void queryClient.invalidateQueries({ queryKey: inboxKey });
            }
        },
    };
}
