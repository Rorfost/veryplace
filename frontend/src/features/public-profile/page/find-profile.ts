import type { NextRequest } from "next/server";
import {
    findLogin,
    LOGIN_COOKIE,
} from "@/features/account/session/login-state";
import { withIds } from "@/lib/api-path";
import { askBackend } from "@/lib/ask-backend";
import type { PublicProfile } from "../queries";

const LONGEST_WAIT_IN_MILLISECONDS = 5000;

export type FoundProfile = PublicProfile | "nobody" | "too many" | "problem";

/** For the server. */
export async function findProfile(
    username: string,
    visitor: Headers,
): Promise<FoundProfile> {
    const address = visitor.get("X-Forwarded-For");

    try {
        const response = await askBackend(
            withIds("/profiles/{username}", { username }),
            {
                // For the limit that stops somebody who collects usernames.
                headers: address ? { "X-Forwarded-For": address } : {},
                longestWait: LONGEST_WAIT_IN_MILLISECONDS,
            },
        );

        if (response.ok) {
            return await response.json();
        }

        return response.status === 404
            ? "nobody"
            : response.status === 429
              ? "too many"
              : "problem";
    } catch {
        // No connection, or no answer in time.
        return "problem";
    }
}

/**
 * For the proxy. Only before the page starts, a visitor can still get the status 404 or a real redirect.
 * Returns the page to open in place of this one, "nobody" for an address without a profile, or nothing.
 */
export async function checkProfileAddress({
    nextUrl,
    headers,
    cookies,
}: NextRequest) {
    const username = nextUrl.pathname.match(/^\/u\/(\w+)$/)?.[1];

    if (!username) {
        return undefined;
    }

    const profile = await findProfile(username, headers);

    if (typeof profile === "string") {
        if (profile !== "nobody") {
            // The page itself says why it does not open now.
            return undefined;
        }

        // Only the owner comes to the place where a private profile becomes public.
        const login = await findLogin(cookies.get(LOGIN_COOKIE)?.value);
        const isOwner =
            login.status === "logged in" &&
            login.account.username === username.toLowerCase();

        return isOwner ? { path: "/profile" } : profile;
    }

    // An old username still leads to its owner, and so do capital letters.
    return profile.username === username
        ? undefined
        : { path: `/u/${profile.username}` };
}
