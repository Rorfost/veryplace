import {
    hashKey,
    MutationCache,
    QueryCache,
    QueryClient,
} from "@tanstack/react-query";
import { ApiError } from "./api-client";

/** The account of the user who is logged in. "LoginWatcher" keeps it up to date. */
export const ACCOUNT_KEY = ["accounts", "me"];

/** More about the username of that user: a suggestion, the old one and the next change. */
export const USERNAME_KEY = [...ACCOUNT_KEY, "username"];

/** A new email of that user that is not confirmed yet, and when the next change is possible. */
export const EMAIL_CHANGE_KEY = [...ACCOUNT_KEY, "email-change"];

/** What that user chose in the settings. */
export const SETTINGS_KEY = [...ACCOUNT_KEY, "settings"];

/** What happened with the security of that account, such as logins. */
export const SECURITY_EVENTS_KEY = [...ACCOUNT_KEY, "security-events"];

/** The devices where that user is logged in. */
export const SESSIONS_KEY = ["sessions"];

/**
 * The first page after the login. Each visit loads it again. A change that a user can make on this
 * page itself has to do the same.
 */
export const DASHBOARD_KEY = ["dashboard"];

/** If the admin area is open in this browser. "AdminGate" keeps it up to date. */
export const ADMIN_ACCESS_KEY = ["admin", "access"];

/**
 * The "gcTime" of a mutation with a password or a secret. Otherwise, TanStack Query keeps what was
 * sent for five minutes.
 */
export const FORGET_AT_ONCE = 0;

const MAX_RETRIES = 2;

/** True for a lost connection or a problem on our side. Other answers would be the same again. */
function mayGoAway(error: Error) {
    return (
        error instanceof ApiError && (error.status === 0 || error.status >= 500)
    );
}

export function createQueryClient() {
    /**
     * When any request finds out that the login has ended, or that the admin area has locked, the
     * whole app must know it.
     */
    function checkLoginAfter(error: Error) {
        const code = error instanceof ApiError ? error.code : undefined;

        if (code === "UNAUTHORIZED") {
            void queryClient.invalidateQueries({
                queryKey: ACCOUNT_KEY,
                exact: true,
            });
        }

        if (code === "ADMIN_LOCKED") {
            void queryClient.invalidateQueries({ queryKey: ADMIN_ACCESS_KEY });
        }
    }

    const queryClient = new QueryClient({
        queryCache: new QueryCache({
            onError: (error, query) => {
                if (query.queryHash !== hashKey(ACCOUNT_KEY)) {
                    checkLoginAfter(error);
                }
            },
        }),

        mutationCache: new MutationCache({ onError: checkLoginAfter }),

        defaultOptions: {
            queries: {
                retry: (failures, error) =>
                    failures < MAX_RETRIES && mayGoAway(error),

                // By default, a query without internet waits and shows no error.
                networkMode: "always",
                refetchOnReconnect: true,
            },

            mutations: {
                // The first try may have worked even when the answer got lost, so a second one
                // could save the same thing twice.
                retry: false,
                networkMode: "always",
            },
        },
    });

    return queryClient;
}
