/** The end of a public link: "/s/k7m2xq9r" has a code, "/s/raj/my-guide" the name that a user chose. */
export type SharedLink = { code: string } | { username: string; name: string };

const PART = "([\\w-]{1,50})";
const SHARED_LINK = new RegExp(`^/s/${PART}(?:/${PART})?$`);

/** Returns null for an address that can never be a shared link. */
export function readSharedLink(pathname: string): SharedLink | null {
    const parts = SHARED_LINK.exec(pathname);

    if (!parts) {
        return null;
    }

    const [, first, second] = parts;

    return second ? { username: first, name: second } : { code: first };
}
