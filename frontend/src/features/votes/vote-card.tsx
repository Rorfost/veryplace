import { useId, useState } from "react";
import { BellIcon } from "lucide-react";
import { MoreDetails } from "@/components/more-details";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { toast } from "@/components/ui/toast";
import type { CollectionPlace } from "@/features/collections/collection-place";
import { LogInToTakePart } from "@/features/wanted-tap/log-in-to-take-part";
import { rememberTap } from "@/features/wanted-tap/wanted-tap";
import { countOf } from "@/lib/count-of";
import { toDayAndTime } from "@/lib/day-name";
import { AddAnswer } from "./add-answer";
import { afterTap, choicesOf, inOrder, isFull, nameOfAnswer } from "./ballot";
import { type Choice, useManageVote, useMyVote, type Vote } from "./queries";
import { VoteAnswer } from "./vote-answer";
import { VoteMenu } from "./vote-menu";

type VoteCardProps = { place: CollectionPlace; vote: Vote };

/** One question. A tap on an answer is the vote, and another tap changes it. */
export function VoteCard({ place, vote }: VoteCardProps) {
    const titleId = useId();
    const myVote = useMyVote(place, vote.id);
    const [now] = useState(Date.now);
    const [needsLogin, setNeedsLogin] = useState(false);
    const { cannotVote, isEnded, answers } = vote;
    const collectionId = "collectionId" in place ? place.collectionId : null;
    const mayVote = cannotVote === null || cannotVote === "LOG_IN";
    const isMuch = answers.length > MOST_AT_ONCE && !isEnded;

    function tap(answerId: string, choice: Choice) {
        const choices = afterTap(vote, answerId, choice);

        if (cannotVote === "LOG_IN" && "visitKey" in place) {
            rememberTap({
                kind: "vote",
                visitKey: place.visitKey,
                voteId: vote.id,
                choices,
            });
            setNeedsLogin(true);
            return;
        }

        myVote.mutate(choices, { onError: showProblem });
    }

    return (
        <article
            aria-labelledby={titleId}
            className="rounded-xl border bg-card p-4 sm:p-5"
        >
            <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                    <h2
                        id={titleId}
                        dir="auto"
                        className="font-display text-xl font-bold tracking-tight text-pretty wrap-anywhere"
                    >
                        {vote.question}
                    </h2>
                    <p className="mt-0.5 flex flex-wrap gap-x-4 text-sm text-muted-foreground tabular-nums">
                        <span>{describeWay(vote)}</span>
                        <span>
                            {countOf(vote.voters, "person", "people")} voted
                        </span>
                        {isEnded ? (
                            <span>Ended</span>
                        ) : (
                            vote.endsAt && (
                                <span>
                                    Ends {toDayAndTime(vote.endsAt, now)}
                                </span>
                            )
                        )}
                    </p>
                </div>

                {collectionId && vote.canManage && (
                    <VoteMenu collectionId={collectionId} vote={vote} />
                )}
            </div>

            <ul className="mt-4 flex flex-col gap-2">
                {inOrder(vote)
                    .slice(0, isMuch ? MOST_AT_ONCE : undefined)
                    .map((answer) => (
                        <VoteAnswer
                            key={answer.id}
                            vote={vote}
                            answer={answer}
                            isOff={!mayVote || (isFull(vote) && !answer.mine)}
                            onTap={(choice) => tap(answer.id, choice)}
                        />
                    ))}
            </ul>

            {isMuch && (
                <MoreDetails
                    title={`${countOf(answers.length - MOST_AT_ONCE, "more answer")}`}
                >
                    <ul className="flex flex-col gap-2">
                        {inOrder(vote)
                            .slice(MOST_AT_ONCE)
                            .map((answer) => (
                                <VoteAnswer
                                    key={answer.id}
                                    vote={vote}
                                    answer={answer}
                                    isOff={
                                        !mayVote ||
                                        (isFull(vote) && !answer.mine)
                                    }
                                    onTap={(choice) => tap(answer.id, choice)}
                                />
                            ))}
                    </ul>
                </MoreDetails>
            )}

            {vote.peopleAddAnswers && cannotVote === null && (
                <AddAnswer place={place} vote={vote} />
            )}

            <Notes vote={vote} />

            {collectionId && (vote.missing?.length ?? 0) > 0 && (
                <Missing collectionId={collectionId} vote={vote} />
            )}

            <WhoSaidWhat vote={vote} />

            <LogInToTakePart
                isOpen={needsLogin}
                onClose={() => setNeedsLogin(false)}
                title="Log in, so nobody votes twice"
            />
        </article>
    );
}

/** A long list stays short enough to see the things below it. */
const MOST_AT_ONCE = 8;

function describeWay(vote: Vote) {
    if (vote.way === "HEARTS") {
        return "Give a heart to everything you like";
    }

    if (vote.way === "YES_MAYBE_NO") {
        return "Say yes, maybe or no";
    }

    return vote.maxChoices === 1
        ? "Choose one"
        : `Choose up to ${vote.maxChoices}`;
}

const reasons: Record<NonNullable<Vote["hidden"]>, string> = {
    LOG_IN: "Only people who log in see the result.",
    VOTE_FIRST: "You see the result after your vote.",
    AT_END: "Everybody sees the result at the end.",
    TOO_FEW:
        "The result shows when 3 people voted, so nobody can guess who said what.",
};

/** What is good to know before a tap, and why something is not there. */
function Notes({ vote }: { vote: Vote }) {
    const { hidden, cannotVote, showsNames, isEnded } = vote;
    const left = vote.maxChoices - choicesOf(vote).length;

    const notes = [
        cannotVote === "ONLY_PEOPLE" &&
            "Only people whom the owner invited can vote.",
        vote.way === "CHOOSE" &&
            vote.maxChoices > 1 &&
            cannotVote === null &&
            (left > 0
                ? `You can choose ${left} more.`
                : "To choose another one, take one back first."),
        hidden && reasons[hidden],
        !showsNames && "Nobody sees who voted for what, not even the owner.",
        showsNames && !isEnded && "Everybody sees names.",
    ].filter(Boolean);

    return (
        notes.length > 0 && (
            <p
                aria-live="polite"
                className="mt-3 text-sm text-pretty text-muted-foreground"
            >
                {notes.join(" ")}
            </p>
        )
    );
}

type MissingProps = { collectionId: string; vote: Vote };

/** Only for the person who started it. */
function Missing({ collectionId, vote }: MissingProps) {
    const { remind } = useManageVote(collectionId, vote.id);
    const names = new Intl.ListFormat("en").format(
        vote.missing?.map(({ name }) => name) ?? [],
    );

    return (
        <div className="mt-3 flex flex-wrap items-center justify-between gap-x-4 gap-y-2 border-t pt-3 text-sm">
            <p className="min-w-0 text-pretty wrap-anywhere">
                Did not vote yet: {names}
            </p>
            {vote.canRemind ? (
                <Button
                    variant="outline"
                    size="sm"
                    loading={remind.isPending}
                    onClick={() =>
                        remind.mutate(undefined, {
                            onSuccess: () =>
                                toast.add({
                                    type: "success",
                                    title: "They get an email",
                                }),
                            onError: showProblem,
                        })
                    }
                >
                    <BellIcon aria-hidden="true" />
                    Remind once
                </Button>
            ) : (
                <span className="text-muted-foreground">Reminded</span>
            )}
        </div>
    );
}

const words: Record<Choice, string> = { YES: "Yes", MAYBE: "Maybe", NO: "No" };

/** All names, because the tiles next to an answer show only a few. */
function WhoSaidWhat({ vote }: { vote: Vote }) {
    const rows = vote.answers
        .map((answer) => ({
            id: answer.id,
            name: nameOfAnswer(answer),
            people: answer.result?.people ?? [],
        }))
        .filter(({ people }) => people.length > 0);

    if (rows.length === 0) {
        return null;
    }

    return (
        <div className="mt-1 text-sm">
            <MoreDetails title="Who voted for what">
                <dl className="flex flex-col gap-3">
                    {rows.map(({ id, name, people }) => (
                        <div key={id}>
                            <dt
                                dir="auto"
                                className="font-semibold wrap-anywhere"
                            >
                                {name}
                            </dt>
                            <dd className="wrap-anywhere text-muted-foreground">
                                {people
                                    .map(({ isMe, person, choice }) => {
                                        const who = isMe
                                            ? "You"
                                            : (person?.name ??
                                              "Somebody who left");

                                        return vote.way === "YES_MAYBE_NO"
                                            ? `${who} (${words[choice].toLowerCase()})`
                                            : who;
                                    })
                                    .join(", ")}
                            </dd>
                        </div>
                    ))}
                </dl>
            </MoreDetails>
        </div>
    );
}
