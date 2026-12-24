import { cache } from "react";
import { cookies } from "next/headers";
import type { ApiAnswer } from "@/lib/api-contract";

export type Account = ApiAnswer<"get", "/accounts/me">;

export type LoginState =
    | { status: "logged in"; account: Account }
    | { status: "logged out" }
    /** The backend did not answer. The user may still be logged in, so do not ask for the password. */
    | { status: "unknown" };

export const LOGIN_COOKIE = "__Host-session";
const LONGEST_WAIT_IN_MILLISECONDS = 5000;

/** For the server. Asks the backend whose login this is. */
export async function findLogin(
    loginCookie: string | undefined,
): Promise<LoginState> {
    if (!loginCookie) {
        return { status: "logged out" };
    }

    try {
        const response = await fetch(
            `${process.env.BACKEND_ADDRESS}/api/v1/accounts/me`,
            {
                headers: { Cookie: `${LOGIN_COOKIE}=${loginCookie}` },
                cache: "no-store",
                signal: AbortSignal.timeout(LONGEST_WAIT_IN_MILLISECONDS),
            },
        );

        if (response.status === 401) {
            return { status: "logged out" };
        }

        if (response.ok) {
            return { status: "logged in", account: await response.json() };
        }
    } catch {
        // No connection, no answer in time, or an answer that is not from our backend.
    }

    return { status: "unknown" };
}

/**
 * Who opened this page. This is the only data that pages on the server load. The browser loads
 * everything else with "api".
 */
export const getLoginState = cache(async () =>
    findLogin((await cookies()).get(LOGIN_COOKIE)?.value),
);
