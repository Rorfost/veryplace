"use client";

import { useState } from "react";
import { ItemRow } from "@/components/item-row";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { countOf } from "@/lib/count-of";
import { timeAgo } from "@/lib/time-ago";
import { InboxHeading } from "../inbox/inbox-heading";
import { InboxList } from "../inbox/inbox-list";
import { type WorkStatus, workStatusChoices } from "../inbox/work-status";
import { sharedItemLooks } from "../shared-item-looks";
import { describeReasons } from "./case-names";
import { type ReportCase, useReportCases } from "./queries";

const emptyTexts: Record<WorkStatus, string> = {
    NEW: "Nobody reported anything new. Links that people report will stand here.",
    IN_PROGRESS: "You are not working on any report.",
    RESOLVED: "The reports that you decided about will stand here.",
};

/** Every link that somebody reported. All reports about one link are one row. */
export function ReportsScreen() {
    const [status, setStatus] = useState<WorkStatus>("NEW");
    const cases = useReportCases(status);

    return (
        <>
            <InboxHeading />

            <section
                aria-label="Reported links"
                className="flex max-w-3xl flex-col gap-4"
            >
                <ChoiceGroup
                    aria-label="Which reports"
                    options={workStatusChoices}
                    value={status}
                    onValueChange={setStatus}
                />

                <InboxList
                    query={cases}
                    thing="report"
                    emptyText={emptyTexts[status]}
                >
                    {(reportCase, now) => (
                        <CaseRow
                            key={reportCase.id}
                            reportCase={reportCase}
                            now={now}
                        />
                    )}
                </InboxList>
            </section>
        </>
    );
}

function CaseRow({ reportCase, now }: { reportCase: ReportCase; now: number }) {
    const { id, kind, link, reasons, lastReportAt } = reportCase;
    const reports = reasons.reduce((sum, reason) => sum + reason.reports, 0);

    return (
        <ItemRow
            icon={sharedItemLooks[kind].icon}
            href={`/admin/reports/${id}`}
            title={link}
            details={describeReasons(reasons)}
            side={[countOf(reports, "report"), timeAgo(lastReportAt, now)]}
        />
    );
}
