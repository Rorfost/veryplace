import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer, ApiPath } from "@/lib/api-contract";

export type Analytics = ApiAnswer<"get", "/links/{linkId}/analytics">;

/** The address of the numbers of one link or one text. */
export type AnalyticsPath = Extract<ApiPath<"get">, `${string}/analytics`>;

/** How often people opened an item in the last days, with today as the last day. */
export function useAnalytics(
    path: AnalyticsPath,
    itemKey: string[],
    days: string,
) {
    return useQuery<Analytics, ApiError>({
        queryKey: [...itemKey, "analytics", days],
        queryFn: ({ signal }) =>
            api.get(path, {
                signal,
                query: {
                    days,
                    // A day starts at midnight where the user is.
                    timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone,
                },
            }),
        // The old numbers stay until the new ones are here, so the page does not jump.
        placeholderData: keepPreviousData,
    });
}
