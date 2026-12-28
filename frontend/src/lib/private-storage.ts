import { withStorage } from "./storage";

/*
 * For what a user wrote and VeryPlace does not have yet. It stays in this browser until it is saved.
 * A logout deletes it, because other people may use the same browser.
 */

const PREFIX = "veryplace-private:";

/** For browsers that block the storage or when it is full. It lives as long as the page. */
const memory = new Map<string, string>();

let isClosed = false;

export const privateStorage = {
    /** Returns false when the text is gone as soon as the page closes. */
    write(name: string, text: string) {
        if (isClosed) {
            return false;
        }

        const isKept = withStorage((storage) => {
            storage.setItem(PREFIX + name, text);
            return true;
        });

        if (isKept) {
            memory.delete(name);
            return true;
        }

        // An older text must not come back later.
        withStorage((storage) => storage.removeItem(PREFIX + name));
        memory.set(name, text);

        return false;
    },

    read: (name: string) =>
        memory.get(name) ??
        withStorage((storage) => storage.getItem(PREFIX + name)) ??
        undefined,

    remove(name: string) {
        memory.delete(name);
        withStorage((storage) => storage.removeItem(PREFIX + name));
    },

    names: () => [
        ...memory.keys(),
        ...(withStorage((storage) =>
            Object.keys(storage)
                .filter((key) => key.startsWith(PREFIX))
                .map((key) => key.slice(PREFIX.length)),
        ) ?? []),
    ],
};

const openTexts = new Set<() => Promise<void>>();

/** For a text on the screen that saves itself. Returns a function that forgets it again. */
export function saveBeforeLogout(save: () => Promise<void>) {
    openTexts.add(save);

    return () => {
        openTexts.delete(save);
    };
}

/** Before a logout. Returns false when VeryPlace still does not have everything. */
export async function saveOpenTexts() {
    await Promise.all([...openTexts].map((save) => save()));

    return privateStorage.names().length === 0;
}

/** After a logout. Nothing is written anymore, also not in the last moment of the page. */
export function closePrivateStorage() {
    isClosed = true;
    privateStorage.names().forEach(privateStorage.remove);
}
