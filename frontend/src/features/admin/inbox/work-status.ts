import type { ApiAnswer } from "@/lib/api-contract";

type ReportCases = ApiAnswer<"get", "/admin/report-cases">;

/** How far the admin is with something that people sent us. */
export type WorkStatus = ReportCases["items"][number]["status"];

export const workStatusNames: Record<WorkStatus, string> = {
    NEW: "New",
    IN_PROGRESS: "In progress",
    RESOLVED: "Resolved",
};

/** For the filter above a list. */
export const workStatusChoices = [
    { value: "NEW", label: workStatusNames.NEW },
    { value: "IN_PROGRESS", label: workStatusNames.IN_PROGRESS },
    { value: "RESOLVED", label: workStatusNames.RESOLVED },
] as const;
