import { useState } from "react";
import { DayCalendar } from "@/components/day-calendar";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Dialog,
    DialogContent,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import type { Collection } from "@/features/collections/queries";
import { momentIn } from "@/lib/calendar-day";
import { countOf } from "@/lib/count-of";
import { MAX_ANSWER } from "./add-answer";
import { type NewVote, useStartVote } from "./queries";
import {
    MAX_QUESTION,
    normalRules,
    toRules,
    VoteRulesFields,
} from "./vote-rules-fields";

const MAX_ANSWERS = 30;

type NewVoteDialogProps = {
    collection: Collection;
    isOpen: boolean;
    onClose: () => void;
};

/** A question for everybody in a collection. */
export function NewVoteDialog({
    collection,
    isOpen,
    onClose,
}: NewVoteDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>Ask a question</DialogTitle>
                </DialogHeader>
                <NewVoteForm collection={collection} onClose={onClose} />
            </DialogContent>
        </Dialog>
    );
}

type About = "answers" | "days" | "things";
type Way = "one" | "some" | "hearts" | "three";

const ways: { value: Way; label: string }[] = [
    { value: "one", label: "Choose one" },
    { value: "some", label: "Choose some" },
    { value: "hearts", label: "Hearts" },
    { value: "three", label: "Yes, maybe, no" },
];

/** What fits best most of the time. The user can choose another one. */
const normalWay: Record<About, Way> = {
    answers: "one",
    days: "three",
    things: "hearts",
};

const EVERYTHING = "everything";

type NewVoteFormProps = Omit<NewVoteDialogProps, "isOpen">;

function NewVoteForm({ collection, onClose }: NewVoteFormProps) {
    const start = useStartVote(collection.id);
    const today = momentIn(useTimeZone(), useState(Date.now)[0]).date;
    const [rules, setRules] = useState(normalRules);
    const [about, setAbout] = useState<About>("answers");
    const [way, setWay] = useState<Way>("one");
    const [max, setMax] = useState("3");
    const [texts, setTexts] = useState(["", ""]);
    const [days, setDays] = useState<string[]>([]);
    const [sectionId, setSectionId] = useState(EVERYTHING);
    const [problem, setProblem] = useState<string>();
    const hasThings = collection.things.length > 1;

    const answers: NewVote["answers"] = {
        answers: texts
            .map((text) => text.trim())
            .filter(Boolean)
            .map((text) => ({ text })),
        days: days.map((day) => ({ day })),
        things: undefined,
    }[about];

    function findProblem() {
        if (rules.question.trim() === "") {
            return "Write your question first.";
        }

        return answers && answers.length < 2 && !rules.peopleAddAnswers
            ? "Give at least two answers, or let people add some."
            : undefined;
    }

    function send(event: React.FormEvent) {
        event.preventDefault();
        const found = findProblem();
        setProblem(found);

        if (found) {
            return;
        }

        start.mutate(
            {
                about: about === "things" ? "THINGS" : "ANSWERS",
                sectionId:
                    about === "things" && sectionId !== EVERYTHING
                        ? sectionId
                        : undefined,
                way:
                    way === "hearts"
                        ? "HEARTS"
                        : way === "three"
                          ? "YES_MAYBE_NO"
                          : "CHOOSE",
                maxChoices:
                    way === "one"
                        ? 1
                        : way === "some"
                          ? Math.max(Number(max) || 2, 2)
                          : undefined,
                rules: toRules({
                    ...rules,
                    peopleAddAnswers:
                        about !== "things" && rules.peopleAddAnswers,
                }),
                answers,
            },
            { onSuccess: onClose },
        );
    }

    /** There is always one empty line at the end, so nobody needs a button for the next one. */
    function changeText(index: number, text: string) {
        const next = texts.with(index, text);
        const isLast = index === texts.length - 1;

        setTexts(
            isLast && text !== "" && texts.length < MAX_ANSWERS
                ? [...next, ""]
                : next,
        );
    }

    const shownProblem = problem ?? start.error?.message;

    return (
        <form onSubmit={send} noValidate className="flex flex-col gap-6">
            <Field>
                <FieldLabel>Question</FieldLabel>
                <Input
                    autoFocus
                    dir="auto"
                    autoComplete="off"
                    placeholder="Where do we stay?"
                    maxLength={MAX_QUESTION}
                    value={rules.question}
                    onChange={({ target }) =>
                        setRules({ ...rules, question: target.value })
                    }
                />
            </Field>

            <Field>
                <FieldLabel>What can people choose?</FieldLabel>
                <ChoiceGroup
                    options={[
                        { value: "answers", label: "My answers" },
                        { value: "days", label: "Days" },
                        ...(hasThings
                            ? [
                                  {
                                      value: "things" as const,
                                      label: "Things in here",
                                  },
                              ]
                            : []),
                    ]}
                    value={about}
                    onValueChange={(about) => {
                        setAbout(about);
                        setWay(normalWay[about]);
                    }}
                />
            </Field>

            {about === "answers" && (
                <fieldset className="flex flex-col gap-2">
                    <legend className="sr-only">Answers</legend>
                    {texts.map((text, index) => (
                        <Input
                            // The lines never change their order.
                            key={index}
                            dir="auto"
                            autoComplete="off"
                            aria-label={`Answer ${index + 1}`}
                            placeholder={`Answer ${index + 1}`}
                            maxLength={MAX_ANSWER}
                            value={text}
                            onChange={({ target }) =>
                                changeText(index, target.value)
                            }
                        />
                    ))}
                </fieldset>
            )}

            {about === "days" && (
                <div>
                    <DayCalendar
                        days={days}
                        today={today}
                        onChange={(days) =>
                            days.length <= MAX_ANSWERS && setDays(days)
                        }
                    />
                    <p
                        aria-live="polite"
                        className="mt-2 text-sm text-muted-foreground"
                    >
                        {days.length === 0
                            ? "Click on every day that is possible."
                            : `${countOf(days.length, "day")} to choose from`}
                    </p>
                </div>
            )}

            {about === "things" && collection.sections.length > 0 && (
                <Field>
                    <FieldLabel>Which things?</FieldLabel>
                    <ChoiceGroup
                        options={[
                            { value: EVERYTHING, label: "Everything" },
                            ...collection.sections.map(({ id, title }) => ({
                                value: id,
                                label: title,
                            })),
                        ]}
                        value={sectionId}
                        onValueChange={setSectionId}
                    />
                </Field>
            )}

            <Field>
                <FieldLabel>How do they vote?</FieldLabel>
                <ChoiceGroup
                    options={ways}
                    value={way}
                    onValueChange={setWay}
                />
            </Field>

            {way === "some" && (
                <Field>
                    <FieldLabel>How many can one person choose?</FieldLabel>
                    <Input
                        type="number"
                        inputMode="numeric"
                        min={2}
                        max={MAX_ANSWERS}
                        value={max}
                        onChange={({ target }) => setMax(target.value)}
                        className="max-w-28"
                    />
                </Field>
            )}

            <VoteRulesFields
                rules={rules}
                onChange={setRules}
                isAboutThings={about === "things"}
            />

            {shownProblem && <Alert variant="error">{shownProblem}</Alert>}

            <DialogFooter>
                <Button type="button" variant="outline" onClick={onClose}>
                    Cancel
                </Button>
                <Button type="submit" loading={start.isPending}>
                    Start vote
                </Button>
            </DialogFooter>
        </form>
    );
}
