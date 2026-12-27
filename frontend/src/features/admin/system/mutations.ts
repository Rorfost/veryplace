import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { HISTORY_KEY } from "../history/queries";
import { JOBS_KEY } from "./queries";

/** The backend does not wait for the end of the job. The list says how it went. */
export function useStartJob(name: string) {
    return useMutation<void, ApiError>({
        mutationFn: () =>
            api.post(withIds("/admin/jobs/{name}/runs", { name })),
        onSuccess: useNewState(),
    });
}

export function useTryEmailsAgain() {
    return useMutation<void, ApiError>({
        mutationFn: () => api.post("/admin/failed-events/tries"),
        onSuccess: useNewState(),
    });
}

/** The button waits until the list is new. Each start is also an entry in the history. */
function useNewState() {
    const queryClient = useQueryClient();

    return () => {
        void queryClient.invalidateQueries({ queryKey: HISTORY_KEY });

        return queryClient.invalidateQueries({ queryKey: JOBS_KEY });
    };
}
