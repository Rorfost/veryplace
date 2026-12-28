import { PageSection } from "@/components/page-section";
import { toDeviceName } from "@/features/account/device-name";
import { lookOf } from "@/features/account/security-activity/security-event-looks";
import { toDayAndTime } from "@/lib/day-name";
import { ActionRow } from "../history/action-row";
import { HistoryRow } from "../history/history-row";
import { useHistory } from "../history/queries";
import { InboxList } from "../inbox/inbox-list";
import { CaseRow } from "../reports/case-row";
import { useReportCasesOf, useSecurityEventsOf } from "./queries";

type SectionProps = { userId: string };

/** What people reported of this user. */
export function ReportSection({ userId }: SectionProps) {
    return (
        <PageSection
            title="Reports"
            help="Shared things of this user that somebody reported, also the ones that you finished."
        >
            <InboxList
                query={useReportCasesOf(userId)}
                thing="report"
                emptyText="Nobody reported anything of this user."
            >
                {(reportCase, now) => (
                    <CaseRow
                        key={reportCase.id}
                        reportCase={reportCase}
                        now={now}
                    />
                )}
            </InboxList>
        </PageSection>
    );
}

/** Logins, and changes such as a new password. */
export function ActivitySection({ userId }: SectionProps) {
    return (
        <PageSection
            title="Security activity"
            help="The logins and the changes to this account in the last 90 days. The user sees the same list."
        >
            <InboxList
                query={useSecurityEventsOf(userId)}
                thing="event"
                emptyText="Nothing happened in the last 90 days."
            >
                {(event, now) => {
                    const { icon, text, byTeam } = lookOf(event);
                    const time = toDayAndTime(event.createdAt, now);

                    return (
                        <HistoryRow
                            key={event.id}
                            icon={icon}
                            title={text}
                            footer={
                                byTeam
                                    ? time
                                    : `${toDeviceName(event)}, ${time}`
                            }
                        />
                    );
                }}
            </InboxList>
        </PageSection>
    );
}

/** What the admin did with this account. */
export function TeamSection({ userId }: SectionProps) {
    return (
        <PageSection
            title="What our team did"
            help="Who did what, when and why. The user sees the changes, but never your notes."
        >
            <InboxList
                query={useHistory("CHANGES", userId)}
                thing="action"
                emptyText="Our team did not change anything here."
            >
                {(action, now) => (
                    <ActionRow
                        key={action.id}
                        action={action}
                        now={now}
                        isOnUserPage
                    />
                )}
            </InboxList>
        </PageSection>
    );
}
