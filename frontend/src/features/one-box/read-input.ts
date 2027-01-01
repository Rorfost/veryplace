/** What the user typed or pasted. */
export type Input =
    | { kind: "websites"; addresses: string[] }
    | { kind: "secret" }
    | { kind: "text" };

/** Finds out what a text is. It stays in the browser, so nobody else sees a password. */
export function readInput(text: string): Input {
    const lines = text
        .split("\n")
        .map((line) => line.trim())
        .filter(Boolean);

    if (lines.length > 0 && lines.every(isAddress)) {
        return { kind: "websites", addresses: [...new Set(lines)] };
    }

    return { kind: looksSecret(text.trim()) ? "secret" : "text" };
}

/** Such as "example.com/guide". The last part of the name has only letters. */
const WEBSITE =
    /^(https?:\/\/)?([\p{L}\d-]+\.)+(\p{L}{2,}|xn--[a-z\d-]+)(:\d+)?([/?#]\S*)?$/iu;

/** For names such as "report.pdf", which look like a website. */
const FILE_ENDING =
    /^(txt|md|pdf|docx?|xlsx?|pptx?|csv|json|xml|html?|js|ts|py|java|jpe?g|png|gif|webp|svg|heic|mp[34]|mov|wav|zip|rar)$/i;

function isAddress(line: string) {
    const website = WEBSITE.exec(line);

    if (!website) {
        return false;
    }

    const [, scheme, , ending, , path] = website;

    return Boolean(scheme || path || !FILE_ENDING.test(ending));
}

/** Such as "Password: hello" or "PIN is 1234". */
const NAMED_SECRET =
    /\b(password|passwort|passcode|passwd|pwd|pin|cvv|cvc)\b\s*(:|=|\bis\b)\s*\S+/i;

/** A longer text is a note about something, also when it has a password in it. */
const LONGEST_SECRET = 200;

function looksSecret(text: string) {
    return (
        text.length <= LONGEST_SECRET &&
        (NAMED_SECRET.test(text) || isCardNumber(text) || isPassword(text))
    );
}

/** One word with many kinds of characters, such as "xK9!mPq2". */
function isPassword(text: string) {
    if (/\s/.test(text) || /^\S+@\S+\.\S+$/.test(text)) {
        return false;
    }

    const kinds = [/[a-z]/, /[A-Z]/, /\d/, /[^\p{L}\d]/u].filter((kind) =>
        kind.test(text),
    ).length;

    return (
        (kinds === 4 && text.length >= 8) ||
        (kinds === 3 && /\d/.test(text) && text.length >= 12)
    );
}

/** The last digit of every card number fits to the others (the Luhn check). */
function isCardNumber(text: string) {
    if (!/^\d[\d -]{11,22}\d$/.test(text)) {
        return false;
    }

    const digits = [...text.replace(/\D/g, "")].map(Number).reverse();
    const sum = digits
        .map((digit, index) => (index % 2 === 1 ? digit * 2 : digit))
        .reduce((sum, value) => sum + (value > 9 ? value - 9 : value), 0);

    return digits.length >= 13 && digits.length <= 19 && sum % 10 === 0;
}
