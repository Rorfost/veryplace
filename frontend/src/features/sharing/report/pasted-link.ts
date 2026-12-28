import { readSharedLink } from "../shared-link";

/**
 * Finds "/s/raj/my-trip" in what somebody pastes, with or without "https://" and the domain. Returns
 * null for a link of another website. It leaves out the end after "#", which can be the key of a
 * secret.
 */
export function readPastedLink(pasted: string): string | null {
    const { origin, protocol, host } = window.location;
    const text = pasted.trim();
    const hasProtocol = /^https?:\/\//i.test(text);

    const address = URL.parse(
        hasProtocol || text.startsWith("/") ? text : `${protocol}//${text}`,
        origin,
    );

    if (address?.host !== host) {
        return null;
    }

    const path = address.pathname.replace(/\/$/, "");

    return readSharedLink(path) && path;
}
