"use client";

import { ExternalLinkIcon } from "lucide-react";
import { MainHeading } from "@/components/main-heading";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { buttonVariants } from "@/components/ui/button-variants";
import { CopyButton } from "@/components/ui/copy-button";
import { toDayAndTime } from "@/lib/day-name";
import { Fact, Facts } from "../inbox/facts";
import { InboxPage } from "../inbox/inbox-page";
import { workStatusNames } from "../inbox/work-status";
import { sharedItemLooks } from "../shared-item-looks";
import { UserLink } from "../users/user-link";
import { describeNow, describeReasons, nameOfCase } from "./case-names";
import { DecisionSection } from "./decision-section";
import { type CaseDetails, useReportCase } from "./queries";
import { ReportsSection } from "./reports-section";

/** One reported link: what we know about it, and what the admin can do. */
export function CaseScreen({ caseId }: { caseId: string }) {
    return (
        <InboxPage
            query={useReportCase(caseId)}
            thing="report"
            list={{ address: "/admin/reports", name: "Reported links" }}
        >
            {(details, now) => (
                <div className="flex flex-col gap-10">
                    <CaseFacts details={details} now={now} />
                    <DecisionSection details={details} now={now} />
                    <ReportsSection reportCase={details.reportCase} />
                </div>
            )}
        </InboxPage>
    );
}

function CaseFacts({ details, now }: { details: CaseDetails; now: number }) {
    const { reportCase, owner, item, reportedWebsites } = details;

    const oldWebsites = reportedWebsites.filter(
        (website) => website !== item?.website,
    );

    return (
        <div className="flex max-w-3xl flex-col gap-6">
            <MainHeading className="text-2xl wrap-anywhere md:text-3xl">
                {nameOfCase(reportCase)}
            </MainHeading>

            <Facts>
                <Fact name="Status">{workStatusNames[reportCase.status]}</Fact>
                <Fact name="Reasons">
                    {describeReasons(reportCase.reasons)}
                </Fact>
                <Fact name="Last report">
                    {toDayAndTime(reportCase.lastReportAt, now)}
                </Fact>
                <Fact name="Kind">{sharedItemLooks[reportCase.kind].name}</Fact>
                <Fact name="Shared by">
                    {owner ? (
                        <UserLink user={owner} />
                    ) : (
                        "Somebody without an account"
                    )}
                </Fact>
                <Fact name="Now">{describeNow(details)}</Fact>

                {item?.hasPassword && (
                    <Fact name="Password">
                        Only people with the password see more.
                    </Fact>
                )}

                {/* The websites are only words. A click on a bad one could hurt the admin. */}
                {item?.website && (
                    <Fact name="Website now">
                        <span translate="no">{item.website}</span>
                    </Fact>
                )}

                {oldWebsites.length > 0 && (
                    <Fact name="Website in the reports">
                        <ul translate="no" className="flex flex-col gap-1">
                            {oldWebsites.map((website) => (
                                <li key={website}>{website}</li>
                            ))}
                        </ul>
                    </Fact>
                )}
            </Facts>

            {reportCase.link === null && (
                <Alert variant="info">
                    <AlertTitle>You cannot see the content</AlertTitle>
                    <AlertDescription>
                        Somebody with access reported it. Decide with the words
                        in the reports. When you turn it off, only its owner can
                        open it.
                    </AlertDescription>
                </Alert>
            )}

            <LinkButtons details={details} />
        </div>
    );
}

function LinkButtons({
    details: { reportCase, item },
}: {
    details: CaseDetails;
}) {
    // To stop something without a link, we make one that never worked.
    const isOnlyOurs = reportCase.link === null && item?.status !== "ACTIVE";

    if (!item?.path || isOnlyOurs) {
        return null;
    }

    return (
        <div className="flex flex-wrap items-center gap-3">
            <OpenButton
                kind={reportCase.kind}
                item={item}
                address={item.path}
            />
            <CopyButton
                variant="outline"
                // The panel has the same address as the shared links.
                text={new URL(item.path, window.location.origin).href}
                label="Copy link"
            />
        </div>
    );
}

/**
 * The admin sees a text, a note, a file or a profile like every other visitor. A short link would open a website that
 * may be dangerous, and a secret would be gone for the person who should read it.
 */
function OpenButton({
    kind,
    item,
    address,
}: {
    kind: CaseDetails["reportCase"]["kind"];
    item: NonNullable<CaseDetails["item"]>;
    address: string;
}) {
    const canLook = ["TEXT", "NOTE", "FILE", "PROFILE"].includes(kind);

    if (!canLook || item.hasPassword || item.status !== "ACTIVE") {
        return null;
    }

    return (
        <a
            href={address}
            target="_blank"
            rel="noreferrer"
            className={buttonVariants({ variant: "outline" })}
        >
            <ExternalLinkIcon aria-hidden="true" />
            Open the {kind.toLowerCase()}
            <span className="sr-only">(new tab)</span>
        </a>
    );
}
