import type { NextRequest } from "next/server";
import { isInsidePage } from "@/lib/page-address";
import { type Account, findLogin, LOGIN_COOKIE } from "./login-state";

/** Who may know that a page exists. */
function findRule(pathname: string): ((account: Account) => boolean) | null {
    if (isInsidePage(pathname, "/admin")) {
        return ({ isAdmin }) => isAdmin;
    }

    // "/developers" itself is for everybody. It says how to find the pages inside it.
    if (pathname.startsWith("/developers/")) {
        return ({ isDeveloper }) => isDeveloper;
    }

    return null;
}

/**
 * True when this visitor must see the same 404 page as for an address that does not exist. The
 * proxy asks this, because only the proxy can still give the page the status 404.
 */
export async function isHiddenPage({ cookies, nextUrl }: NextRequest) {
    const mayKnow = findRule(nextUrl.pathname);

    if (!mayKnow) {
        return false;
    }

    const login = await findLogin(cookies.get(LOGIN_COOKIE)?.value);

    // Without an answer of the backend, the page itself says that VeryPlace is not available.
    return (
        login.status === "logged out" ||
        (login.status === "logged in" && !mayKnow(login.account))
    );
}
