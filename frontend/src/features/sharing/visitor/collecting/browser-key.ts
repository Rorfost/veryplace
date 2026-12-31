import { withStorage } from "@/lib/storage";

const STORAGE_KEY = "veryplace-browser-key";

/** For a browser that blocks the storage. Then it works until the page closes. */
let keyOfThisPage: string | undefined;

/**
 * A random key that only this browser has. Without an account, it is the only way to show people what
 * they sent and to let them take it back. It says nothing about the person or the device.
 */
export function getBrowserKey() {
    const saved = withStorage((storage) => storage.getItem(STORAGE_KEY));

    if (saved) {
        return saved;
    }

    keyOfThisPage ??= [...crypto.getRandomValues(new Uint8Array(32))]
        .map((byte) => byte.toString(16).padStart(2, "0"))
        .join("");
    const key = keyOfThisPage;
    withStorage((storage) => storage.setItem(STORAGE_KEY, key));

    return key;
}
