"use client";

import { useState } from "react";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { InboxHeading } from "../inbox/inbox-heading";
import { InboxList } from "../inbox/inbox-list";
import { type WorkStatus, workStatusChoices } from "../inbox/work-status";
import { CaseRow } from "./case-row";
import { useReportCases } from "./queries";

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
                className="flex max-w-5xl flex-col gap-4"
            >
                <ChoiceGroup
                    look="quiet"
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
