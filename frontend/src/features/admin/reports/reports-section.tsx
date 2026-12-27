import { PageSection } from "@/components/page-section";
import { toDayAndTime } from "@/lib/day-name";
import { EmailLink } from "../inbox/email-link";
import { InboxList } from "../inbox/inbox-list";
import { reasonNames } from "./case-names";
import { type ReportCase, useReportsOf } from "./queries";

/** What each person wrote about the link. */
export function ReportsSection({ reportCase }: { reportCase: ReportCase }) {
    const reports = useReportsOf(reportCase.id);

    return (
        <PageSection
            title="What people wrote"
            help="We do not know who they are. People who left an email get an answer from VeryPlace after your decision. Nobody checked if the email is right."
        >
            <InboxList
                query={reports}
                thing="report"
                emptyText="These reports are older than one year, so we deleted them."
            >
                {(report, now) => (
                    <li
                        key={report.id}
                        className="flex flex-col gap-1.5 border-b py-5 first:pt-0"
                    >
                        <p className="flex flex-wrap justify-between gap-x-6">
                            <span className="font-semibold">
                                {reasonNames[report.reason]}
                            </span>
                            <span className="text-muted-foreground tabular-nums">
                                {toDayAndTime(report.sentAt, now)}
                            </span>
                        </p>

                        {report.details && (
                            <p
                                dir="auto"
                                className="max-w-prose wrap-anywhere whitespace-pre-line"
                            >
                                {report.details}
                            </p>
                        )}

                        {/* The owner gave the item a new name after this report. */}
                        {report.link !== reportCase.link && (
                            <p className="wrap-anywhere text-muted-foreground">
                                The link was {report.link}
                            </p>
                        )}

                        {report.email && (
                            <p className="text-muted-foreground">
                                Wants an answer:{" "}
                                <EmailLink
                                    email={report.email}
                                    subject="Your report to VeryPlace"
                                />
                            </p>
                        )}
                    </li>
                )}
            </InboxList>
        </PageSection>
    );
}
