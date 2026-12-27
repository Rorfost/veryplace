import { reportReasons } from "@/features/sharing/report/reasons";
import type { CaseDecision, CaseDetails, ReportCase } from "./queries";

type Reason = ReportCase["reasons"][number]["reason"];

export const reasonNames = Object.fromEntries(
    reportReasons.map(({ value, label }) => [value, label]),
) as Record<Reason, string>;

/** Such as "Phishing (3), Spam". */
export function describeReasons(reasons: ReportCase["reasons"]) {
    return reasons
        .map(({ reason, reports }) =>
            reports > 1
                ? `${reasonNames[reason]} (${reports.toLocaleString("en")})`
                : reasonNames[reason],
        )
        .join(", ");
}

const decisionNames: Record<CaseDecision, string> = {
    TURNED_OFF: "Turned off",
    NOTHING_WRONG: "Nothing is wrong",
    TURNED_ON: "Turned on again",
    ITEM_GONE: "Resolved, because the owner deleted it",
};

/** Such as "Turned off: Phishing". */
export function describeDecision({
    decision,
    reason,
}: CaseDetails["decisions"][number]) {
    return reason && reason !== "DANGEROUS_WEBSITE"
        ? `${decisionNames[decision]}: ${reasonNames[reason]}`
        : decisionNames[decision];
}

/** If people can open the link now, and why not. */
export function describeNow({ item, owner }: CaseDetails) {
    switch (item?.status) {
        case undefined:
            return "Deleted by its owner";

        case "ACTIVE":
            return "People can open it";

        case "TURNED_OFF":
            return whyOff(owner);

        case "EXPIRED":
            return "Expired";

        case "USED_UP":
            return "Used up";

        case "BLOCKED":
            return item?.blockReason === "DANGEROUS_WEBSITE"
                ? "Off, because Google warns about its website"
                : "Turned off by you";
    }
}

/** The backend says "turned off" also when the whole account is off. */
function whyOff(owner: CaseDetails["owner"]) {
    switch (owner?.status) {
        case "DELETED":
            return "Off, because the account of its owner is deleted";

        case "BLOCKED":
            return "Off, because you blocked its owner";

        default:
            return "Turned off by its owner";
    }
}

export function describeOwner(owner: CaseDetails["owner"]) {
    return owner
        ? (owner.username ?? owner.name)
        : "Somebody without an account";
}
