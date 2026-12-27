import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

export type Overview = ApiAnswer<"get", "/admin/overview">;

export const OVERVIEW_KEY = ["admin", "overview"];

/**
 * The numbers of the whole app. They come again when the admin comes back to the tab, but never by
 * themselves. Otherwise an open page would count as a use, and the area would never lock.
 */
export function useOverview() {
    return useQuery<Overview, ApiError>({
        queryKey: OVERVIEW_KEY,
        queryFn: ({ signal }) => api.get("/admin/overview", { signal }),
    });
}
