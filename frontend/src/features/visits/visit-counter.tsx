"use client";

import { useEffect } from "react";
import { describeVisit } from "./describe-visit";

/** The browser forgets it when the tab closes, so the next time is a new visit. */
const COUNTED_KEY = "veryplace-visit-counted";

const PHONE = "(pointer: coarse) and (max-width: 767px)";

/** False for the first page of a tab. Without storage, we do not count, because each page would be a visit. */
function wasCounted() {
    try {
        const isCounted = sessionStorage.getItem(COUNTED_KEY) !== null;
        sessionStorage.setItem(COUNTED_KEY, "yes");

        return isCounted;
    } catch {
        return true;
    }
}

/** A link of our own that opened a new tab. The visitor was already here. */
const isFromOurOwnPage = () =>
    document.referrer.startsWith(`${window.location.origin}/`);

/** Shows nothing. Tells the backend one time for each tab that somebody opened VeryPlace. */
export function VisitCounter() {
    useEffect(() => {
        if (wasCounted() || isFromOurOwnPage()) {
            return;
        }

        const visit = describeVisit(
            window.location.pathname,
            document.referrer,
            window.matchMedia(PHONE).matches,
        );

        // Not with "api", because this needs no token, and nobody has to wait for the answer.
        fetch("/api/v1/visits", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(visit),
            credentials: "omit",
            keepalive: true,
        }).catch(() => {});
    }, []);

    return null;
}
