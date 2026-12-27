import { useMutation } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { useInboxCache } from "../inbox/use-inbox-cache";
import { type CaseDecision, type CaseDetails, CASES_KEY } from "./queries";
import type { TurnOffValues } from "./schemas";

type NewDecision = {
    decision: CaseDecision;
    /** Only to turn the link off. */
    reason?: TurnOffValues["reason"];
};

export function useDecide(caseId: string) {
    const cache = useInboxCache(CASES_KEY, caseId);

    return useMutation<CaseDetails, ApiError, NewDecision>({
        mutationFn: (decision) =>
            api.post(
                withIds("/admin/report-cases/{caseId}/decisions", { caseId }),
                decision,
            ),
        onSuccess: cache.showSaved,
        onError: cache.checkAfter,
    });
}

/** Says if the admin already works on it. */
export function useChangeProgress(caseId: string) {
    const cache = useInboxCache(CASES_KEY, caseId);

    return useMutation<CaseDetails, ApiError, { inProgress: boolean }>({
        mutationFn: (progress) =>
            api.patch(
                withIds("/admin/report-cases/{caseId}", { caseId }),
                progress,
            ),
        onSuccess: cache.showSaved,
        onError: cache.checkAfter,
    });
}
