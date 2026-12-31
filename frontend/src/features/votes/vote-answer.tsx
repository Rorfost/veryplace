import { cn } from "cn";
import {
    CheckIcon,
    CircleHelpIcon,
    HeartIcon,
    type LucideIcon,
    StarIcon,
    XIcon,
} from "lucide-react";
import { UserTile } from "@/components/user-tile";
import { countOf } from "@/lib/count-of";
import { nameOfAnswer } from "./ballot";
import type { Answer, Choice, Vote } from "./queries";

type VoteAnswerProps = {
    vote: Vote;
    answer: Answer;
    /** Nobody can tap it now. The card says why. */
    isOff: boolean;
    onTap: (choice: Choice) => void;
};

/** One answer: the button to vote, and how many people chose it. */
export function VoteAnswer(props: VoteAnswerProps) {
    const isChosen = props.vote.chosenId === props.answer.id;

    return (
        <li>
            {isChosen && (
                <p className="mb-1 flex items-center gap-1.5 text-sm font-semibold text-soft-foreground">
                    <StarIcon aria-hidden="true" className="size-4" />
                    Decided
                </p>
            )}
            {props.vote.way === "YES_MAYBE_NO" ? (
                <ThreeChoices {...props} />
            ) : (
                <OneTap {...props} />
            )}
        </li>
    );
}

const shareOf = (count: number, vote: Vote) =>
    vote.voters === 0 ? 0 : Math.round((count / vote.voters) * 100);

/** The whole row is the button, and the bar behind the text shows the result. */
function OneTap({ vote, answer, isOff, onTap }: VoteAnswerProps) {
    const { mine, result } = answer;
    const isMine = mine === "YES";
    const isHeart = vote.way === "HEARTS";
    const Icon = isHeart ? HeartIcon : CheckIcon;
    const name = nameOfAnswer(answer);

    return (
        <button
            type="button"
            aria-pressed={isMine}
            aria-label={
                result ? `${name}, ${countOf(result.yes, "vote")}` : name
            }
            disabled={isOff}
            onClick={() => onTap("YES")}
            className={cn(
                "relative flex min-h-12 w-full cursor-pointer items-center gap-3 overflow-hidden rounded-lg border border-input bg-background px-3 py-2 text-left",
                "transition-[border-color] duration-150 hover:border-input-hover motion-reduce:transition-none",
                "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring disabled:cursor-default disabled:hover:border-input",
                isMine && "border-primary hover:border-primary",
            )}
        >
            <Bar percent={result ? shareOf(result.yes, vote) : 0} />

            <span
                className={cn(
                    "relative grid size-6 shrink-0 place-items-center border border-input bg-background",
                    vote.maxChoices === 1 ? "rounded-full" : "rounded-md",
                    isHeart && "border-transparent bg-transparent",
                    isMine &&
                        !isHeart &&
                        "border-primary bg-primary text-primary-foreground",
                    isMine && isHeart && "text-primary",
                )}
            >
                <Icon
                    aria-hidden="true"
                    className={cn(
                        isHeart ? "size-5" : "size-4",
                        !isMine && !isHeart && "invisible",
                        isMine && isHeart && "fill-current",
                    )}
                />
            </span>

            <span
                dir="auto"
                className={cn(
                    "relative min-w-0 flex-1 wrap-anywhere",
                    isMine && "font-semibold",
                )}
            >
                {name}
            </span>

            {result && (
                <span className="relative flex shrink-0 items-center gap-2 font-semibold tabular-nums">
                    <Voters answer={answer} />
                    {result.yes}
                </span>
            )}
        </button>
    );
}

const three: { choice: Choice; word: string; icon: LucideIcon }[] = [
    { choice: "YES", word: "Yes", icon: CheckIcon },
    { choice: "MAYBE", word: "Maybe", icon: CircleHelpIcon },
    { choice: "NO", word: "No", icon: XIcon },
];

const numberOf = ({ result }: Answer, choice: Choice) =>
    result && { YES: result.yes, MAYBE: result.maybe, NO: result.no }[choice];

/** For a day: three buttons that are also the table with the numbers. */
function ThreeChoices({ vote, answer, isOff, onTap }: VoteAnswerProps) {
    const name = nameOfAnswer(answer);

    return (
        <div
            role="group"
            aria-label={name}
            className="relative flex flex-wrap items-center gap-x-3 gap-y-2 overflow-hidden rounded-lg border bg-background px-3 py-2"
        >
            <Bar
                percent={answer.result ? shareOf(answer.result.yes, vote) : 0}
            />
            <span
                dir="auto"
                className="relative min-w-24 flex-1 font-medium wrap-anywhere"
            >
                {name}
            </span>
            <span className="relative max-sm:hidden">
                <Voters answer={answer} />
            </span>
            <span className="relative flex gap-1.5">
                {three.map(({ choice, word, icon: Icon }) => {
                    const count = numberOf(answer, choice);
                    const isMine = answer.mine === choice;

                    return (
                        <button
                            key={choice}
                            type="button"
                            aria-pressed={isMine}
                            aria-label={
                                count === null
                                    ? word
                                    : `${word}, ${countOf(count, "person", "people")}`
                            }
                            title={word}
                            // A person can still change an answer when the vote is open.
                            disabled={isOff}
                            onClick={() => onTap(choice)}
                            className={cn(
                                "flex h-11 min-w-14 cursor-pointer items-center justify-center gap-1.5 rounded-lg border border-input bg-card px-2.5 text-sm font-semibold tabular-nums",
                                "transition-[background-color,border-color] duration-150 hover:border-input-hover motion-reduce:transition-none",
                                "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring disabled:cursor-default disabled:hover:border-input",
                                isMine &&
                                    "border-primary bg-primary text-primary-foreground hover:border-primary",
                            )}
                        >
                            <Icon aria-hidden="true" className="size-4" />
                            {count ?? (
                                <span className="max-sm:sr-only">{word}</span>
                            )}
                        </button>
                    );
                })}
            </span>
        </div>
    );
}

function Bar({ percent }: { percent: number }) {
    return (
        <span
            aria-hidden="true"
            style={{ transform: `scaleX(${percent / 100})` }}
            className="absolute inset-0 origin-left bg-soft transition-transform duration-300 ease-out motion-reduce:transition-none"
        />
    );
}

const MOST_TILES = 4;

/** The first few people who said yes. The number next to it counts all of them. */
function Voters({ answer }: { answer: Answer }) {
    const people = (answer.result?.people ?? []).flatMap(
        ({ person, choice }) => (person && choice === "YES" ? [person] : []),
    );

    return (
        people.length > 0 && (
            <span className="flex -space-x-1.5">
                {people.slice(0, MOST_TILES).map((person, index) => (
                    <UserTile
                        key={`${person.username ?? person.name} ${index}`}
                        name={person.name}
                        photoUrl={person.photoUrl}
                        className="size-6 rounded-md border border-background text-xs"
                    />
                ))}
            </span>
        )
    );
}
