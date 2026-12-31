import { useSyncExternalStore } from "react";
import type { SharedLink } from "../../shared-link";

/*
 * Opening a collection gives a key for this visit. This tab keeps it, so a reload does not count as
 * one more open and does not ask for the password again. The backend decides how long it works.
 */

const listeners = new Set<() => void>();

/** For a browser that does not let a website save anything. */
const withoutStorage = new Map<string, string>();

const nameOf = (link: SharedLink) => `visit ${Object.values(link).join("/")}`;

function readVisit(link: SharedLink) {
    const name = nameOf(link);

    try {
        return sessionStorage.getItem(name) ?? withoutStorage.get(name) ?? null;
    } catch {
        return withoutStorage.get(name) ?? null;
    }
}

export function saveVisit(link: SharedLink, visitKey: string) {
    const name = nameOf(link);

    try {
        sessionStorage.setItem(name, visitKey);
    } catch {
        withoutStorage.set(name, visitKey);
    }

    listeners.forEach((tell) => tell());
}

export function forgetVisit(link: SharedLink) {
    const name = nameOf(link);
    withoutStorage.delete(name);

    try {
        sessionStorage.removeItem(name);
    } catch {
        // Then nothing is in it.
    }

    listeners.forEach((tell) => tell());
}

function listen(tell: () => void) {
    listeners.add(tell);

    return () => {
        listeners.delete(tell);
    };
}

/** The key of this visit, or null before the collection opens. Undefined while the page starts. */
export const useVisit = (link: SharedLink) =>
    useSyncExternalStore<string | null | undefined>(
        listen,
        () => readVisit(link),
        () => undefined,
    );
