import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

export type DailyNumbers = ApiAnswer<"get", "/admin/daily-numbers">;

/** The totals of the whole app for one day. A number is null when nobody knows it. */
export type DayNumbers = DailyNumbers["days"][number];

/** The last days, with today at the end. */
export function useDailyNumbers(days: string) {
    return useQuery<DailyNumbers, ApiError>({
        queryKey: ["admin", "daily-numbers", days],
        queryFn: ({ signal }) =>
            api.get("/admin/daily-numbers", {
                signal,
                query: { days },
            }),
        placeholderData: keepPreviousData,
    });
}
