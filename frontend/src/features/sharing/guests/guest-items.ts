import { useSyncExternalStore } from "react";
import { z } from "zod";
import { toLongDate } from "@/lib/long-date";
import { withStorage } from "@/lib/storage";

const STORAGE_KEY = "veryplace-guest-items";

/** The backend takes at most this many at once when somebody keeps them. */
const MOST_ITEMS = 100;

/** After its end, the backend keeps an item for this time. An account can still save it. */
const DAYS_AFTER_THE_END = 30;

const DAY = 24 * 60 * 60 * 1000;

const itemSchema = z.object({
    id: z.string(),
    /** Whoever has it can delete the item, or move it into an account. */
    key: z.string(),
    kind: z.enum(["link", "text"]),
    shortUrl: z.url(),
    /** So people know what it was: the long address, or the first line of the text. */
    label: z.string(),
    expiresAt: z.string(),
});

/** Something that this browser shared without an account. */
export type GuestItem = z.infer<typeof itemSchema>;

const listeners = new Set<() => void>();

/** The last text that we read or wrote, and the list in it. */
let lastText: string | null = null;
let lastItems: GuestItem[] = [];

function getItems() {
    const text = withStorage((storage) => storage.getItem(STORAGE_KEY));

    // Undefined when the browser blocks storage. Then the list lasts until the tab is closed. And
    // React needs the same list as before as long as nothing changed.
    if (text !== undefined && text !== lastText) {
        lastText = text;
        lastItems = readItems(text);
    }

    return lastItems;
}

function readItems(text: string | null) {
    try {
        return z
            .array(itemSchema)
            .parse(JSON.parse(text ?? "[]"))
            .filter(isThere);
    } catch {
        // Not from us, or from a very old version.
        return [];
    }
}

function isThere({ expiresAt }: GuestItem) {
    const deletedAt = Date.parse(expiresAt) + DAYS_AFTER_THE_END * DAY;

    return deletedAt > Date.now();
}

function setItems(items: GuestItem[]) {
    const text = JSON.stringify(items);

    lastText = text;
    lastItems = items;

    withStorage((storage) => storage.setItem(STORAGE_KEY, text));
    listeners.forEach((listener) => listener());
}

/** The newest one is the first in the list. */
export function rememberGuestItem(item: GuestItem) {
    setItems([item, ...getItems()].slice(0, MOST_ITEMS));
}

export function forgetGuestItems(ids: string[]) {
    setItems(getItems().filter(({ id }) => !ids.includes(id)));
}

function subscribe(listener: () => void) {
    listeners.add(listener);
    // From another tab.
    window.addEventListener("storage", listener);

    return () => {
        listeners.delete(listener);
        window.removeEventListener("storage", listener);
    };
}

const onServer = () => undefined;

/** What this browser shared without an account. Undefined on the server, which cannot know it. */
export function useGuestItems() {
    return useSyncExternalStore<GuestItem[] | undefined>(
        subscribe,
        getItems,
        onServer,
    );
}

/** The part of the link that tells one item from another, such as "/s/my-guide". */
export function toPath({ shortUrl }: GuestItem) {
    return new URL(shortUrl).pathname;
}

/** Such as "Works until 23 January 2027". */
export function describeEnd({ expiresAt }: GuestItem) {
    const hasEnded = Date.parse(expiresAt) <= Date.now();

    return `${hasEnded ? "Ended on" : "Works until"} ${toLongDate(expiresAt)}`;
}
