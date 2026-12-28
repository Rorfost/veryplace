import { useQuery } from "@tanstack/react-query";
import { ASK_AGAIN_AFTER } from "@/features/bookmarks/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { DASHBOARD_KEY } from "@/lib/query-client";

export type Dashboard = ApiAnswer<"get", "/dashboard">;

/** A few items of each kind, in one request. */
export function useDashboard() {
    return useQuery<Dashboard, ApiError>({
        queryKey: DASHBOARD_KEY,
        queryFn: ({ signal }) => api.get("/dashboard", { signal }),
        // Until the website of a new bookmark has told us its title.
        refetchInterval: ({ state }) =>
            state.data?.bookmarks.some(({ lookingUp }) => lookingUp)
                ? ASK_AGAIN_AFTER
                : false,
    });
}
