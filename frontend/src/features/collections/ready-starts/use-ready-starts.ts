import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { NOTES_KEY } from "@/features/notes/queries";
import { TASKS_KEY } from "@/features/tasks/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { DASHBOARD_KEY } from "@/lib/query-client";
import { reloadCollections } from "../mutations";

/** A collection that is ready to start with, and the names of everything in it. */
export type ReadyStart = ApiAnswer<"get", "/ready-starts">["starts"][number];

export function useReadyStarts() {
    return useQuery<ReadyStart[], ApiError>({
        queryKey: ["ready-starts"],
        queryFn: async ({ signal }) =>
            (await api.get("/ready-starts", { signal })).starts,
        // They change only with a new version of VeryPlace.
        staleTime: Infinity,
    });
}

/** Makes a collection out of it. Returns the ID. */
export function useStart() {
    const queryClient = useQueryClient();

    return useMutation<{ id: string }, ApiError, ReadyStart["id"]>({
        mutationFn: (start) => api.post("/ready-starts", { start }),
        onSuccess: () => {
            // It brings new notes and tasks.
            void queryClient.invalidateQueries({ queryKey: NOTES_KEY });
            void queryClient.invalidateQueries({ queryKey: TASKS_KEY });
            void queryClient.invalidateQueries({ queryKey: DASHBOARD_KEY });

            return reloadCollections(queryClient);
        },
    });
}
