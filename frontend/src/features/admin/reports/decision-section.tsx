import { useRef } from "react";
import { PageSection } from "@/components/page-section";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { toDayAndTime } from "@/lib/day-name";
import { describeDecision, wordFor } from "./case-names";
import { useChangeProgress, useDecide } from "./mutations";
import type { CaseDecision, CaseDetails } from "./queries";
import { TurnOffButton } from "./turn-off-button";

/**
 * Everything that needs only a yes.
 *
 * @param word such as "link" or "note"
 */
const questionsAbout = (word: string) =>
    ({
        NOTHING_WRONG: {
            button: "Nothing is wrong",
            title: `Nothing is wrong with this ${word}?`,
            description: `The ${word} stays as it is, and people who left an email get an answer. When somebody reports the ${word} again, it comes back to you.`,
            done: "The report is resolved",
        },
        TURNED_ON: {
            button: "Turn on again",
            title: `Turn this ${word} on again?`,
            description:
                word === "link"
                    ? "People can open it again, and its owner can change and delete it. An owner with an account gets an email."
                    : "The people in its list can open it again. Its owner gets an email.",
            done: `The ${word} is on again`,
        },
        ITEM_GONE: {
            button: "Mark as resolved",
            title: "Mark this report as resolved?",
            description: `The owner already deleted the ${word}, so there is nothing to turn off. People who left an email get an answer.`,
            done: "The report is resolved",
        },
    }) satisfies Partial<Record<CaseDecision, unknown>>;

type DecisionSectionProps = {
    details: CaseDetails;
    /** When the page arrived, in milliseconds. */
    now: number;
};

/** What the admin decided until now, and what is possible next. */
export function DecisionSection({ details, now }: DecisionSectionProps) {
    const { reportCase, item, decisions, possibleDecisions } = details;
    const decide = useDecide(reportCase.id);
    const heading = useRef<HTMLHeadingElement>(null);
    const word = wordFor(reportCase);
    const questions = questionsAbout(word);

    function showDone(title: string) {
        toast.add({ type: "success", title });
        // The button that was pressed is gone, so the focus needs a new place.
        heading.current?.focus();
    }

    return (
        <PageSection
            title="Decision"
            help="It counts for everybody at once. You can change it later."
            headingRef={heading}
        >
            <div className="flex flex-col gap-6">
                {item?.blockReason === "DANGEROUS_WEBSITE" && (
                    <Alert variant="info">
                        <AlertTitle>Google warns about the website</AlertTitle>
                        <AlertDescription>
                            Nobody can open the link now, but it works again
                            when Google does not warn any more. Turn it off, and
                            it stays off.
                        </AlertDescription>
                    </Alert>
                )}

                {possibleDecisions.length > 0 && (
                    <div className="flex flex-wrap gap-3">
                        {possibleDecisions.map((decision) =>
                            decision === "TURNED_OFF" ? (
                                <TurnOffButton
                                    key={decision}
                                    caseId={reportCase.id}
                                    word={word}
                                    onDone={showDone}
                                />
                            ) : (
                                <ConfirmDialog
                                    key={decision}
                                    trigger={
                                        <Button variant="outline">
                                            {questions[decision].button}
                                        </Button>
                                    }
                                    title={questions[decision].title}
                                    description={
                                        questions[decision].description
                                    }
                                    confirmLabel={questions[decision].button}
                                    onConfirm={async () => {
                                        await decide.mutateAsync({ decision });
                                        showDone(questions[decision].done);
                                    }}
                                    errorMessage={decide.error?.message}
                                />
                            ),
                        )}
                    </div>
                )}

                {reportCase.status !== "RESOLVED" && (
                    <ProgressButton
                        caseId={reportCase.id}
                        isInProgress={reportCase.status === "IN_PROGRESS"}
                    />
                )}

                <EarlierDecisions decisions={decisions} now={now} />
            </div>
        </PageSection>
    );
}

function ProgressButton({
    caseId,
    isInProgress,
}: {
    caseId: string;
    isInProgress: boolean;
}) {
    const change = useChangeProgress(caseId);

    return (
        <div className="flex flex-col items-start gap-3">
            <FormError>{change.error?.message}</FormError>

            <Button
                variant="ghost"
                // The words start in one line with everything above.
                className="-ml-4"
                loading={change.isPending}
                onClick={() => change.mutate({ inProgress: !isInProgress })}
            >
                {isInProgress ? "Mark as new" : "Mark as in progress"}
            </Button>
        </div>
    );
}

function EarlierDecisions({
    decisions,
    now,
}: {
    decisions: CaseDetails["decisions"];
    now: number;
}) {
    if (decisions.length === 0) {
        return null;
    }

    return (
        <div className="flex flex-col gap-2">
            <h3 className="font-semibold">Your decisions until now</h3>

            <ol className="flex flex-col gap-2">
                {decisions.map((decision) => (
                    <li
                        key={decision.decidedAt}
                        className="flex flex-wrap justify-between gap-x-6"
                    >
                        <span>{describeDecision(decision)}</span>
                        <span className="text-muted-foreground tabular-nums">
                            {toDayAndTime(decision.decidedAt, now)}
                        </span>
                    </li>
                ))}
            </ol>
        </div>
    );
}
