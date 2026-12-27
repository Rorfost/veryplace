import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { usePages } from "../inbox/use-pages";
import type { WorkStatus } from "../inbox/work-status";

/** Everything about one reported link, for a decision. */
export type CaseDetails = ApiAnswer<"get", "/admin/report-cases/{caseId}">;

/** One reported link with a short summary of all its reports. */
export type ReportCase = CaseDetails["reportCase"];

export type CaseDecision = CaseDetails["possibleDecisions"][number];

/** Every request about reported links starts with it. */
export const CASES_KEY = ["admin", "report-cases"];

export const useReportCases = (status: WorkStatus) =>
    usePages([...CASES_KEY, "list", status], ({ signal, cursor }) =>
        api.get("/admin/report-cases", {
            signal,
            query: { status, ...cursor },
        }),
    );

export function useReportCase(caseId: string) {
    return useQuery<CaseDetails, ApiError>({
        queryKey: [...CASES_KEY, "one", caseId],
        queryFn: ({ signal }) =>
            api.get(withIds("/admin/report-cases/{caseId}", { caseId }), {
                signal,
            }),
    });
}

/** What each person wrote about a reported link. */
export const useReportsOf = (caseId: string) =>
    usePages([...CASES_KEY, "reports", caseId], ({ signal, cursor }) =>
        api.get(withIds("/admin/report-cases/{caseId}/reports", { caseId }), {
            signal,
            query: cursor,
        }),
    );
