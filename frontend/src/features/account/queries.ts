import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { SESSIONS_KEY, SETTINGS_KEY, USERNAME_KEY } from "@/lib/query-client";

export type UsernameDetails = ApiAnswer<"get", "/accounts/me/username">;

/** A suggestion for the first username, or when the next change is possible. */
export function useUsernameDetails() {
    return useQuery<UsernameDetails, ApiError>({
        queryKey: USERNAME_KEY,
        queryFn: ({ signal }) => api.get("/accounts/me/username", { signal }),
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

export const usernameCheckKey = (username: string) => [
    "username-availability",
    username,
];
