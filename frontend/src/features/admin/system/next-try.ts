import { toDayAndTime } from "@/lib/day-name";

/** Such as "Next try today at 14:05." */
export function describeNextTry(nextTryAt: string, now: number) {
    // The wait is over, but the job runs only now and then.
    return Date.parse(nextTryAt) <= now
        ? "Next try soon."
        : `Next try ${toDayAndTime(nextTryAt, now)}.`;
}
