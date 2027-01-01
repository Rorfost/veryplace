const toBytes = (text: string) => new TextEncoder().encode(text);

const toHex = (bytes: Uint8Array) =>
    [...bytes].map((byte) => byte.toString(16).padStart(2, "0")).join("");

/** What somebody can do with a text. Each one throws when the text does not fit. */
export const textTools = {
    json: {
        label: "Format JSON",
        run: (text: string) => JSON.stringify(JSON.parse(text), null, 4),
    },
    jsonShort: {
        label: "Shorten JSON",
        run: (text: string) => JSON.stringify(JSON.parse(text)),
    },
    toBase64: {
        label: "To Base64",
        // "btoa" knows no letters such as "é", so it gets the bytes.
        run: (text: string) => btoa(String.fromCharCode(...toBytes(text))),
    },
    fromBase64: {
        label: "From Base64",
        run: (text: string) =>
            new TextDecoder("utf-8", { fatal: true }).decode(
                Uint8Array.from(
                    // The kind for addresses has "-" and "_".
                    atob(text.trim().replace(/-/g, "+").replace(/_/g, "/")),
                    (letter) => letter.charCodeAt(0),
                ),
            ),
    },
    toAddress: {
        label: "To URL",
        run: (text: string) => encodeURIComponent(text),
    },
    fromAddress: {
        label: "From URL",
        run: (text: string) => decodeURIComponent(text),
    },
    hash: {
        label: "SHA-256",
        run: async (text: string) =>
            toHex(
                new Uint8Array(
                    await crypto.subtle.digest("SHA-256", toBytes(text)),
                ),
            ),
    },
};

export type TextTool = keyof typeof textTools;

/** An ID as our database makes them. It starts with the time, so new ones come last in a list. */
export function newId(now = Date.now()) {
    const bytes = crypto.getRandomValues(new Uint8Array(16));

    for (let index = 0; index < 6; index++) {
        bytes[index] = Math.floor(now / 2 ** (8 * (5 - index))) % 256;
    }

    bytes[6] = (bytes[6] & 0x0f) | 0x70;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;

    return toHex(bytes).replace(/^(.{8})(.{4})(.{4})(.{4})/, "$1-$2-$3-$4-");
}

/** Reads seconds or milliseconds since 1970, a date, or an ID of version 7. */
export function readTime(text: string): Date | null {
    const words = text.trim();
    const id = /^([\da-f]{8})-([\da-f]{4})-7/i.exec(words);

    if (id) {
        return new Date(parseInt(id[1] + id[2], 16));
    }

    const isNumber = /^\d{1,15}$/.test(words);
    // Seconds have ten digits until the year 2286.
    const time = isNumber
        ? new Date(Number(words) * (words.length > 10 ? 1 : 1000))
        : new Date(words);

    return words === "" || Number.isNaN(time.getTime()) ? null : time;
}
