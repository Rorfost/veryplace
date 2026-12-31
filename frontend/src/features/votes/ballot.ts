import { shortDay } from "@/lib/calendar-day";
import type { Answer, Choice, Choices, Vote } from "./queries";

/** What this person has chosen now. */
export const choicesOf = ({ answers }: Pick<Vote, "answers">): Choices =>
    answers.flatMap(({ id, mine }) =>
        mine ? [{ answerId: id, choice: mine }] : [],
    );

/**
 * The choices after a tap. A second tap on the same choice takes it back. With only one choice, the
 * new one takes the place of the old one.
 */
export function afterTap(
    vote: Pick<Vote, "answers" | "way" | "maxChoices">,
    answerId: string,
    choice: Choice,
): Choices {
    const choices = choicesOf(vote);
    const others = choices.filter((other) => other.answerId !== answerId);
    const isSame = choices.some(
        (old) => old.answerId === answerId && old.choice === choice,
    );

    if (isSame) {
        return others;
    }

    return vote.way === "CHOOSE" && vote.maxChoices === 1
        ? [{ answerId, choice }]
        : [...others, { answerId, choice }];
}

/** True when the person has to take one choice back before the next one. */
export const isFull = (vote: Pick<Vote, "answers" | "way" | "maxChoices">) =>
    vote.way === "CHOOSE" &&
    vote.maxChoices > 1 &&
    choicesOf(vote).length >= vote.maxChoices;

export const nameOfAnswer = ({ text, day }: Pick<Answer, "text" | "day">) =>
    day ? shortDay(day, true) : (text ?? "Without a name");

/** For the order after the end: yes counts more than maybe. */
const pointsOf = ({ result }: Answer) =>
    result ? result.yes * 1000 + result.maybe : 0;

/** The chosen answer is first. After the end, the others follow from the most to the fewest votes. */
export function inOrder({
    answers,
    chosenId,
    isEnded,
}: Pick<Vote, "answers" | "chosenId" | "isEnded">) {
    const sorted = isEnded
        ? answers.toSorted((a, b) => pointsOf(b) - pointsOf(a))
        : answers;

    return [
        ...sorted.filter(({ id }) => id === chosenId),
        ...sorted.filter(({ id }) => id !== chosenId),
    ];
}
