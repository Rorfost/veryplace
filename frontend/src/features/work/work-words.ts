import { countOf } from "@/lib/count-of";
import type { Work, Worker, WorkPlace } from "./queries";

export const isSecret = ({ taking }: Pick<Work, "taking">) =>
    taking === "SECRET" || taking === "SECRET_COUNT";

/** Such as "Mia", or "you" in the middle of a sentence. */
export const nameOfWorker = ({
    isMe,
    person,
}: Pick<Worker, "isMe" | "person">) =>
    isMe ? "you" : (person?.name ?? "somebody who left");

export const isLate = (
    { isDone, untilDay }: Pick<WorkPlace, "isDone" | "untilDay">,
    today: string,
) => !isDone && untilDay !== null && untilDay < today;

/** Free places. Null when this person must not know it. */
export const placesLeft = ({ places, taken }: WorkPlace) =>
    taken === null ? null : Math.max(places - taken, 0);

/** True when people work on this list, so its numbers say something. */
export const isInUse = (work: Work) =>
    !isSecret(work) &&
    (work.taking === "OPEN" ||
        work.places.some(({ taken }) => (taken ?? 0) > 0));

/** Such as "7 of 12 done, 2 are late". */
export function toProgress(places: WorkPlace[], today: string) {
    const done = places.filter(({ isDone }) => isDone).length;
    const late = places.filter((place) => isLate(place, today)).length;
    const text = `${done} of ${places.length} done`;

    return late === 0
        ? text
        : `${text}, ${late} ${late === 1 ? "is" : "are"} late`;
}

/** Who has a thing, such as "Mia and you", "2 of 3 taken" or nothing when it is free. */
export function whoHasIt(place: WorkPlace) {
    const { workers, places, taken } = place;
    const names = new Intl.ListFormat("en").format(
        // "You" stands at the end, as people say it.
        workers
            .toSorted((a, b) => Number(a.isMe) - Number(b.isMe))
            .map(nameOfWorker),
    );
    const numbers =
        places > 1 && taken !== null
            ? `${taken} of ${countOf(places, "place")} taken`
            : undefined;

    if (workers.length === 0) {
        return (
            numbers ??
            (taken === null || taken === 0 ? undefined : "Already taken")
        );
    }

    return numbers ? `${numbers}: ${names}` : names;
}
