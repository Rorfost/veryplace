import { useSyncExternalStore } from "react";

/*
 * A secret is locked in the browser before it goes to our server, and unlocked in the browser of
 * the person who opens it. The key is only in the link, after "#". A browser never sends this part
 * to a server, so nobody at VeryPlace can read a secret, also not with the whole database.
 *
 * The lock is AES-256-GCM. The locked secret is 12 random bytes (the nonce), then the locked bytes.
 */
const ALGORITHM = "AES-GCM";
const KEY_BYTES = 32;
const NONCE_BYTES = 12;

/** 32 bytes as base64url. A link that somebody copied only in part does not fit. */
const KEY_AT_THE_END = /^#([\w-]{43})$/;

/** Every secret gets its own random key. Put it behind the address from our server, after "#". */
export async function lockSecret(text: string) {
    const key = crypto.getRandomValues(new Uint8Array(KEY_BYTES));
    const nonce = crypto.getRandomValues(new Uint8Array(NONCE_BYTES));

    const locked = await crypto.subtle.encrypt(
        { name: ALGORITHM, iv: nonce },
        await prepareKey(key, "encrypt"),
        new TextEncoder().encode(text),
    );

    return {
        encryptedText: toBase64Url(
            new Uint8Array([...nonce, ...new Uint8Array(locked)]),
        ),
        key: toBase64Url(key),
    };
}

/** Fails when the key is wrong, or when somebody changed the locked secret. */
export async function unlockSecret(encryptedText: string, key: string) {
    const bytes = fromBase64Url(encryptedText);

    const text = await crypto.subtle.decrypt(
        { name: ALGORITHM, iv: bytes.subarray(0, NONCE_BYTES) },
        await prepareKey(fromBase64Url(key), "decrypt"),
        bytes.subarray(NONCE_BYTES),
    );

    return new TextDecoder().decode(text);
}

/**
 * The key from the address of this page. It is null when the link is not complete, and undefined
 * while we do not know it yet, because our server never sees this part.
 */
export function useSecretKey() {
    return useSyncExternalStore<string | null | undefined>(
        subscribeToHash,
        readKey,
        () => undefined,
    );
}

/** The page does not load again when only the part after "#" changes. */
function subscribeToHash(onChange: () => void) {
    window.addEventListener("hashchange", onChange);

    return () => window.removeEventListener("hashchange", onChange);
}

function readKey() {
    return KEY_AT_THE_END.exec(window.location.hash)?.[1] ?? null;
}

function prepareKey(key: Uint8Array<ArrayBuffer>, use: "encrypt" | "decrypt") {
    return crypto.subtle.importKey("raw", key, ALGORITHM, false, [use]);
}

function toBase64Url(bytes: Uint8Array) {
    const characters = Array.from(bytes, (byte) => String.fromCharCode(byte));

    return btoa(characters.join(""))
        .replaceAll("+", "-")
        .replaceAll("/", "_")
        .replaceAll("=", "");
}

function fromBase64Url(text: string) {
    const characters = atob(text.replaceAll("-", "+").replaceAll("_", "/"));

    return Uint8Array.from(characters, (character) => character.charCodeAt(0));
}
