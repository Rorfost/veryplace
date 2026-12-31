/**
 * Something that comes from another website or app: from the button in the bookmarks of a browser,
 * or from the "Share" menu of a phone.
 */
export type IncomingThing = {
    /** A website. Empty for words alone. */
    address?: string;
    title?: string;
    text?: string;
    /** When it came, in milliseconds. */
    cameAt: number;
};

const NAME = "veryplace-incoming";

/** Enough for a login. After that, somebody else could sit in front of this computer. */
const KEPT_FOR = 30 * 60 * 1000;

/** The same limits as for a bookmark in the backend. */
export const MAX_TITLE = 200;
export const MAX_TEXT = 1000;

/**
 * It comes after "#" in the address, and a browser never sends that part. So no server and no log
 * knows what somebody saves.
 */
export function readIncoming(hash: string, now: number): IncomingThing {
    const sent = new URLSearchParams(hash.replace(/^#/, ""));
    const title = sent.get("title")?.trim() || undefined;
    const text = sent.get("text")?.trim() || undefined;
    const address = sent.get("address")?.trim() || undefined;

    if (address) {
        return { address, title, text, cameAt: now };
    }

    // Android puts the address into the text, sometimes behind the title.
    const found = /https?:\/\/\S+/i.exec(text ?? "") ?? undefined;

    if (!found) {
        return {
            text: [title, text].filter(Boolean).join("\n") || undefined,
            cameAt: now,
        };
    }

    const words = text!.replace(found[0], "").trim();

    return {
        address: found[0],
        title: title ?? (words.split("\n")[0] || undefined),
        text: words && words !== title ? words : undefined,
        cameAt: now,
    };
}

/** It stays in this tab, so it is still there after a login. */
export function keepIncoming(thing: IncomingThing) {
    withTab((storage) => storage.setItem(NAME, JSON.stringify(thing)));
}

export function findIncoming(now: number): IncomingThing | undefined {
    const saved = withTab((storage) => storage.getItem(NAME));

    try {
        const thing = saved ? (JSON.parse(saved) as IncomingThing) : undefined;

        return thing && now - thing.cameAt < KEPT_FOR ? thing : undefined;
    } catch {
        return undefined;
    }
}

export function forgetIncoming() {
    withTab((storage) => storage.removeItem(NAME));
}

/** Some browsers block the storage. */
function withTab<T>(action: (storage: Storage) => T) {
    try {
        return action(sessionStorage);
    } catch {
        return undefined;
    }
}
