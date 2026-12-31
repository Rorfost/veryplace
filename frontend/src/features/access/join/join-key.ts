/*
 * Somebody opened a link with "Can edit" and wants to edit. Maybe the login comes first, so this tab
 * remembers the key of the visit until then. It is never in an address.
 */

const NAME = "edit-key";

/** For a browser that does not let a website save anything. */
let withoutStorage: string | undefined;

export function saveJoinKey(key: string) {
    withoutStorage = key;

    try {
        sessionStorage.setItem(NAME, key);
    } catch {
        // Then it works only without a login in between.
    }
}

/** Gives the key only one time. */
export function takeJoinKey() {
    const key = readKey();
    withoutStorage = undefined;

    try {
        sessionStorage.removeItem(NAME);
    } catch {
        // Then nothing is in it.
    }

    return key;
}

function readKey() {
    try {
        return sessionStorage.getItem(NAME) ?? withoutStorage;
    } catch {
        return withoutStorage;
    }
}
