import type { NextRequest } from "next/server";
import {
    findLogin,
    LOGIN_COOKIE,
} from "@/features/account/session/login-state";
import { isInsidePage } from "@/lib/page-address";

/**
 * True when this visitor must see the same 404 page as for an address that does not exist. The
 * proxy asks this, because only the proxy can still give the page the status 404.
 */
export async function isHiddenPage({ cookies, nextUrl }: NextRequest) {
    if (!isInsidePage(nextUrl.pathname, "/admin")) {
        return false;
    }

    const login = await findLogin(cookies.get(LOGIN_COOKIE)?.value);

    // Without an answer of the backend, "AdminPages" says that VeryPlace is not available.
    return (
        login.status === "logged out" ||
        (login.status === "logged in" && !login.account.isAdmin)
    );
}
