import {
    type InfiniteData,
    useInfiniteQuery,
    useQuery,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import {
    EMAIL_CHANGE_KEY,
    SECURITY_EVENTS_KEY,
    SESSIONS_KEY,
    SETTINGS_KEY,
    USERNAME_KEY,
} from "@/lib/query-client";

export type UsernameDetails = ApiAnswer<"get", "/accounts/me/username">;

/** A suggestion for the first username, or when the next change is possible. */
export function useUsernameDetails() {
    return useQuery<UsernameDetails, ApiError>({
        queryKey: USERNAME_KEY,
        queryFn: ({ signal }) => api.get("/accounts/me/username", { signal }),
    });
}

export type EmailChange = ApiAnswer<"get", "/accounts/me/email-change">;

/** A new email that is not confirmed yet, and when the next change is possible. */
export function useEmailChange() {
    return useQuery<EmailChange, ApiError>({
        queryKey: EMAIL_CHANGE_KEY,
        queryFn: ({ signal }) =>
            api.get("/accounts/me/email-change", { signal }),
    });
}

export type Settings = ApiAnswer<"get", "/accounts/me/settings">;

export function useSettings() {
    return useQuery<Settings, ApiError>({
        queryKey: SETTINGS_KEY,
        queryFn: ({ signal }) => api.get("/accounts/me/settings", { signal }),
    });
}

export type Device = ApiAnswer<"get", "/sessions">[number];

/** Where the user is logged in. This device is the first one. */
export function useDevices() {
    return useQuery<Device[], ApiError>({
        queryKey: SESSIONS_KEY,
        queryFn: ({ signal }) => api.get("/sessions", { signal }),
    });
}

type SecurityEvents = ApiAnswer<"get", "/accounts/me/security-events">;

export type SecurityEvent = SecurityEvents["items"][number];

/** What happened with the security of the account, newest first. It comes in pages. */
export function useSecurityEvents() {
    return useInfiniteQuery<
        SecurityEvents,
        ApiError,
        InfiniteData<SecurityEvents>,
        string[],
        string | null
    >({
        queryKey: SECURITY_EVENTS_KEY,
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/accounts/me/security-events", {
                signal,
                query: cursor ? { cursor } : undefined,
            }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });
}

export const usernameCheckKey = (username: string) => [
    "username-availability",
    username,
];
