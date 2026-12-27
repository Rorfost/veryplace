/** Only addresses that open a website, an email or a call. The backend has the same rule. */
const SAFE_ADDRESS = /^(?:https?:\/\/|mailto:|tel:)[^\s\p{Cc}]{1,2000}$/iu;

export function isSafeAddress(address: string) {
    return SAFE_ADDRESS.test(address);
}

/**
 * Makes an address out of what people type, such as "example.com" or "asha@example.com". Returns
 * undefined when it cannot be one.
 */
export function toLinkAddress(typed: string) {
    const text = typed.trim();

    if (isSafeAddress(text)) {
        return text;
    }

    const hasAnotherScheme = /^[a-z][a-z0-9+.-]*:(?!\d)/i.test(text);

    if (hasAnotherScheme || !/^[^\s/]+\.[^\s.]/.test(text)) {
        return undefined;
    }

    const isEmail = /^[^\s/@]+@[^\s/@]+$/.test(text);
    const address = isEmail ? `mailto:${text}` : `https://${text}`;

    return isSafeAddress(address) ? address : undefined;
}
