import { MailWarningIcon, MailXIcon } from "lucide-react";
import { PageSection } from "@/components/page-section";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import { countOf } from "@/lib/count-of";
import { toDayAndTime } from "@/lib/day-name";
import { HistoryRow } from "../history/history-row";
import { useDoneMessage } from "../users/use-done-message";
import { emailNameOf } from "./email-names";
import { useTryEmailsAgain } from "./mutations";
import { describeNextTry } from "./next-try";
import type { Jobs } from "./queries";

type EmailSectionProps = {
    jobs: Jobs;
    /** When the list arrived, in milliseconds. */
    now: number;
    onStarted: () => void;
};

/** Emails that could not go out. Only their kind, because the rest is private. */
export function EmailSection({
    jobs: { waitingEvents, givenUpEvents },
    now,
    onStarted,
}: EmailSectionProps) {
    const tryAgain = useTryEmailsAgain();
    const { heading, showDone } = useDoneMessage();

    function handleTryAgain() {
        onStarted();
        tryAgain.mutate(undefined, {
            onSuccess: () =>
                showDone(
                    "We try the emails again",
                    "Only an email that failed in the last two minutes still has to wait.",
                ),
            onError: (error) =>
                toast.add({
                    type: "error",
                    title: "We could not try the emails again",
                    description: error.message,
                }),
        });
    }

    return (
        <PageSection
            title="Failed emails"
            help="We try an email again for one day. You see only what kind it is, and never the address or the text."
            headingRef={heading}
        >
            <div className="flex flex-col gap-8">
                {waitingEvents.length === 0 ? (
                    <p>No email waits for a new try.</p>
                ) : (
                    <div className="flex flex-col items-start gap-4">
                        <ul className="w-full">
                            {waitingEvents.map((waiting) => (
                                <HistoryRow
                                    key={waiting.kind}
                                    icon={MailWarningIcon}
                                    title={emailNameOf(waiting.kind)}
                                    footer={describeNextTry(
                                        waiting.nextTryAt,
                                        now,
                                    )}
                                >
                                    <p className="tabular-nums">
                                        {countOf(waiting.events, "email")} since{" "}
                                        {toDayAndTime(
                                            waiting.firstFailedAt,
                                            now,
                                        )}
                                        , {describeTries(waiting.tries)}
                                    </p>
                                </HistoryRow>
                            ))}
                        </ul>

                        <Button
                            variant="outline"
                            loading={tryAgain.isPending}
                            onClick={handleTryAgain}
                        >
                            Try again now
                        </Button>
                    </div>
                )}

                {givenUpEvents.length > 0 && (
                    <div>
                        <h3 className="font-semibold">
                            Never sent in the last 30 days
                        </h3>
                        <ul>
                            {givenUpEvents.map((givenUp) => (
                                <HistoryRow
                                    key={givenUp.kind}
                                    icon={MailXIcon}
                                    title={emailNameOf(givenUp.kind)}
                                    footer={`${countOf(givenUp.events, "email")}, given up ${toDayAndTime(givenUp.lastGivenUpAt, now)}`}
                                />
                            ))}
                        </ul>
                    </div>
                )}
            </div>
        </PageSection>
    );
}

const describeTries = (tries: number) =>
    tries === 1 ? "tried once" : `tried up to ${tries} times`;
