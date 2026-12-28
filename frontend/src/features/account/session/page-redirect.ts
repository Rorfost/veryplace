import type { NextRequest } from "next/server";
import { isInsidePage } from "@/lib/page-address";
import { loginAddress, pageAfterLogin } from "../next-page";
import { findLogin, LOGIN_COOKIE } from "./login-state";

/** All folders in "app/(app)". This list does not protect them. "PrivatePages" does that. */
export const PRIVATE_PAGES = [
    "/bookmarks",
    "/confirm-new-email",
    "/dashboard",
    "/files",
    "/links",
    "/notes",
    "/profile",
    "/search",
    "/secrets",
    "/settings",
    "/tasks",
    "/texts",
    "/trash",
];

/**
 * Users open it with a link from an email, and the code comes after "#". The browser keeps that part
 * only when the proxy redirects, so here the proxy also has to notice an old login.
 */
const PAGE_WITH_CODE = "/confirm-new-email";

const LOGIN_PAGES = ["/login", "/signup"];

/** Users have a better one inside, with all options. */
const PAGE_FOR_GUESTS = "/share";

/**
 * Finds out before the page starts if the user belongs on another one. A page can also send the
 * user away, but only after the browser has loaded our scripts, and until then it is empty.
 */
export async function findRedirect({ cookies, nextUrl }: NextRequest) {
    const { pathname, search, searchParams } = nextUrl;
    const loginCookie = cookies.get(LOGIN_COOKIE)?.value;

    const isPrivate = PRIVATE_PAGES.some((page) =>
        isInsidePage(pathname, page),
    );

    if (isPrivate && !loginCookie) {
        return loginAddress(pathname + search);
    }

    if (pathname === PAGE_WITH_CODE) {
        const login = await findLogin(loginCookie);

        return login.status === "logged out"
            ? loginAddress(pathname)
            : undefined;
    }

    if (pathname === PAGE_FOR_GUESTS && loginCookie) {
        const login = await findLogin(loginCookie);

        return login.status === "logged in" ? "/links" : undefined;
    }

    // Also after every login with Google, which always comes back to the login page.
    if (LOGIN_PAGES.includes(pathname) && loginCookie) {
        const login = await findLogin(loginCookie);
        const next = searchParams.getAll("next");

        if (login.status === "logged in") {
            return pageAfterLogin(next.length === 1 ? next[0] : undefined);
        }
    }
}
