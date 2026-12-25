/** Opens after a login when the user did not ask for another page. */
export const START_PAGE = "/dashboard";

const OUR_WEBSITE = "https://our-website.invalid";

/** The address of the login page, which opens this page after the login. */
export function loginAddress(nextPage: string) {
    return nextPage === START_PAGE
        ? "/login"
        : `/login?next=${encodeURIComponent(nextPage)}`;
}

/**
 * Adds the code of a link in an email, such as "#token=...". When our server sends the user to the
 * login page first, the browser keeps this part. It never sends it to a server.
 */
export function withLinkCode(page: string) {
    return page.includes("#") ? page : page + window.location.hash;
}

/**
 * Checks "next" from the address of the login page. Anyone can send a link to our login page, and
 * after the login it must never open another website, such as a copy of ours that asks for the
 * password again.
 */
export function pageAfterLogin(next: string | string[] | undefined) {
    if (typeof next !== "string" || !next.startsWith("/")) {
        return START_PAGE;
    }

    // Reads the address in the same way as the browser. "/\another.example" is another website too.
    const address = URL.parse(next, OUR_WEBSITE);

    if (address?.origin !== OUR_WEBSITE) {
        return START_PAGE;
    }

    const page = address.pathname + address.search + address.hash;

    // "/.//another.example" becomes "//another.example", which is also another website.
    return page.startsWith("//") ? START_PAGE : page;
}
