import { readSharedLink } from "../shared-link";

/** The address of a public profile. */
const PROFILE = /^\/u\/\w{1,30}$/;

/**
 * Finds "/s/raj/my-guide" or "/u/raj" in what somebody pastes, with or without "https://" and the domain. Returns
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

    return PROFILE.test(path) || readSharedLink(path) ? path : null;
}
