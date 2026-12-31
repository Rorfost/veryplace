import { ItemRow } from "@/components/item-row";
import { countOf } from "@/lib/count-of";
import { timeAgo } from "@/lib/time-ago";
import { sharedItemLooks } from "../shared-item-looks";
import { describeReasons, nameOfCase } from "./case-names";
import type { ReportCase } from "./queries";

type CaseRowProps = {
    reportCase: ReportCase;
    /** When the list arrived, in milliseconds. */
    now: number;
};

/** One reported link in a list. All reports about it are one row. */
export function CaseRow({ reportCase, now }: CaseRowProps) {
    const { id, kind, reasons, lastReportAt } = reportCase;
    const reports = reasons.reduce((sum, reason) => sum + reason.reports, 0);

    return (
        <ItemRow
            icon={sharedItemLooks[kind].icon}
            href={`/admin/reports/${id}`}
            title={nameOfCase(reportCase)}
            details={describeReasons(reasons)}
            side={[countOf(reports, "report"), timeAgo(lastReportAt, now)]}
        />
    );
}
