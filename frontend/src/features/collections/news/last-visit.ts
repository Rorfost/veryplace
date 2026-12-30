import { z } from "zod";
import { withStorage } from "@/lib/storage";

const STORAGE_KEY = "veryplace-visits";

/** The browser forgets the oldest ones. */
const MAX_VISITS = 100;

/** Somebody who comes back after a short time still sees what was new before. */
const ONE_VISIT = 30 * 60 * 1000;

const visitSchema = z.object({
    id: z.string(),
    /** When the page was open the last time, on the clock of this device. */
    openAt: z.number(),
    /**
     * The newest thing that the person saw in this visit, and in the one before. Both are times of
     * our server, so a wrong clock on the device does not matter.
     */
    seen: z.number(),
    seenBefore: z.number().nullable(),
});

type Visit = z.infer<typeof visitSchema>;

function readVisits(): Visit[] {
    const text = withStorage((storage) => storage.getItem(STORAGE_KEY));

    try {
        return z.array(visitSchema).parse(JSON.parse(text ?? "[]"));
    } catch {
        // It is from a very old version.
        return [];
    }
}

const isSameVisit = (visit: Visit, now: number) =>
    now - visit.openAt < ONE_VISIT;

/**
 * Everything after this moment is new for this person. Null at the first visit, because then
 * everything would be new.
 */
export function findSeenBefore(id: string, now: number) {
    const visit = readVisits().find((visit) => visit.id === id);

    if (!visit) {
        return null;
    }

    return isSameVisit(visit, now) ? visit.seenBefore : visit.seen;
}

/** Only this browser remembers it, so the owner never sees who came back. */
export function rememberVisit(id: string, seen: number, now: number) {
    const visits = readVisits();
    const old = visits.find((visit) => visit.id === id);
    const visit = {
        id,
        openAt: now,
        seen,
        seenBefore: old
            ? isSameVisit(old, now)
                ? old.seenBefore
                : old.seen
            : null,
    };
    const others = visits.filter((visit) => visit !== old);

    withStorage((storage) =>
        storage.setItem(
            STORAGE_KEY,
            JSON.stringify([visit, ...others].slice(0, MAX_VISITS)),
        ),
    );
}
