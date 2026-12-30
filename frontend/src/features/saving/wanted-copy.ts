import { useSyncExternalStore } from "react";
import { z } from "zod";
import { withStorage } from "@/lib/storage";

const STORAGE_KEY = "veryplace-wanted-copy";

/** Long enough to create an account and come back later. */
const DAYS_TO_REMEMBER = 7;

const DAY = 24 * 60 * 60 * 1000;

const wantedSchema = z.object({
    visitKey: z.string(),
    /** One thing of a shared collection. Missing for everything that the link opened. */
    inside: z
        .object({
            kind: z.enum(["NOTE", "TASK", "BOOKMARK", "FILE", "LINK", "TEXT"]),
            id: z.string(),
        })
        .optional(),
    name: z.string(),
    /** The shared page, because the key of a visit ends. */
    page: z.string().startsWith("/"),
    wantedAt: z.number(),
});

/**
 * What a visitor without an account wants to save. This browser remembers it until they are logged
 * in, also when the email of the sign-up opens in another tab.
 */
export type WantedCopy = z.infer<typeof wantedSchema>;

const listeners = new Set<() => void>();

/** React needs the same object as before as long as nothing changed. */
let lastText: string | null = null;
let lastWanted: WantedCopy | null = null;

function getWanted() {
    const text = withStorage((storage) => storage.getItem(STORAGE_KEY));

    // Undefined when the browser blocks storage. Then it lasts until the tab is closed.
    if (text !== undefined && text !== lastText) {
        lastText = text;
        lastWanted = readWanted(text);
    }

    return lastWanted;
}

function readWanted(text: string | null) {
    try {
        const wanted = wantedSchema.parse(JSON.parse(text ?? "null"));

        return wanted.wantedAt + DAYS_TO_REMEMBER * DAY > Date.now()
            ? wanted
            : null;
    } catch {
        // Nothing is there, or it is from a very old version.
        return null;
    }
}

/** Only the last one, so a click is never a surprise much later. */
export function rememberWantedCopy(
    wanted: Omit<WantedCopy, "page" | "wantedAt">,
) {
    lastWanted = {
        ...wanted,
        page: window.location.pathname,
        wantedAt: Date.now(),
    };
    const text = JSON.stringify(lastWanted);
    lastText = text;

    withStorage((storage) => storage.setItem(STORAGE_KEY, text));
    listeners.forEach((listener) => listener());
}

export function forgetWantedCopy() {
    lastText = null;
    lastWanted = null;

    withStorage((storage) => storage.removeItem(STORAGE_KEY));
    listeners.forEach((listener) => listener());
}

function subscribe(listener: () => void) {
    listeners.add(listener);

    return () => {
        listeners.delete(listener);
    };
}

const onServer = () => null;

export const useWantedCopy = () =>
    useSyncExternalStore(subscribe, getWanted, onServer);
