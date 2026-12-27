import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

export type Jobs = ApiAnswer<"get", "/admin/jobs">;
export type Job = Jobs["jobs"][number];

export type Database = ApiAnswer<"get", "/admin/database">;

export const JOBS_KEY = ["admin", "jobs"];

const LOOK_AGAIN_AFTER = 2_000;

/**
 * All background jobs, and the emails that failed.
 *
 * After the admin started something, the page looks again and again until this time, in
 * milliseconds. It must stop, because an open page would count as a use, and the area would never
 * lock.
 */
export function useJobs(watchUntil: number) {
    return useQuery<Jobs, ApiError>({
        queryKey: JOBS_KEY,
        queryFn: ({ signal }) => api.get("/admin/jobs", { signal }),
        refetchInterval: () =>
            Date.now() < watchUntil ? LOOK_AGAIN_AFTER : false,
    });
}

export function useDatabase() {
    return useQuery<Database, ApiError>({
        queryKey: ["admin", "database"],
        queryFn: ({ signal }) => api.get("/admin/database", { signal }),
    });
}
