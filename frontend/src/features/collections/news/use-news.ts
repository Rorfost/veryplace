import { useEffect, useState } from "react";
import { findSeenBefore, rememberVisit } from "./last-visit";

type WithNews = {
    changedAt: string;
    /** "newsAt" is empty when the person did it. */
    things: { newsAt: string | null }[];
};

/**
 * Knows what is new or changed since the last visit in this browser.
 *
 * @param id the collection, or the link that opened it
 */
export function useNews(id: string, { changedAt, things }: WithNews) {
    const [seenBefore] = useState(() => findSeenBefore(id, Date.now()));
    const newest = Math.max(
        Date.parse(changedAt),
        ...things.map(({ newsAt }) => Date.parse(newsAt ?? changedAt)),
    );

    useEffect(() => rememberVisit(id, newest, Date.now()), [id, newest]);

    const isNew = ({ newsAt }: { newsAt: string | null }) =>
        seenBefore !== null &&
        newsAt !== null &&
        Date.parse(newsAt) > seenBefore;

    return { isNew, count: things.filter(isNew).length };
}
