import { expect, test } from "vitest";
import { afterTap, inOrder, isFull } from "./ballot";
import type { Answer, Choice, Vote } from "./queries";

const answer = (id: string, mine: Choice | null = null, yes = 0): Answer => ({
    id,
    text: id,
    day: null,
    mine,
    result: { yes, maybe: 0, no: 0, people: [] },
});

const vote = (way: Vote["way"], maxChoices: number, ...answers: Answer[]) => ({
    way,
    maxChoices,
    answers,
});

const yes = (answerId: string) => ({ answerId, choice: "YES" });

test("with one choice, the new one takes the place of the old one", () => {
    const one = vote("CHOOSE", 1, answer("a", "YES"), answer("b"));

    expect(afterTap(one, "b", "YES")).toEqual([yes("b")]);
});

test("a second tap takes a choice back", () => {
    const hearts = vote("HEARTS", 30, answer("a", "YES"), answer("b", "YES"));

    expect(afterTap(hearts, "a", "YES")).toEqual([yes("b")]);
});

test("a day changes from yes to maybe, and the other days stay", () => {
    const days = vote(
        "YES_MAYBE_NO",
        30,
        answer("a", "YES"),
        answer("b", "NO"),
    );

    expect(afterTap(days, "a", "MAYBE")).toEqual([
        { answerId: "b", choice: "NO" },
        { answerId: "a", choice: "MAYBE" },
    ]);
});

test("a vote for some answers is full after the last choice", () => {
    expect(isFull(vote("CHOOSE", 2, answer("a", "YES"), answer("b")))).toBe(
        false,
    );
    expect(
        isFull(vote("CHOOSE", 2, answer("a", "YES"), answer("b", "YES"))),
    ).toBe(true);
});

test("the decision is on top, also when another answer has more votes", () => {
    const answers = [answer("a", null, 1), answer("b", null, 5), answer("c")];

    expect(
        inOrder({ answers, chosenId: "c", isEnded: true }).map(({ id }) => id),
    ).toEqual(["c", "b", "a"]);
});
