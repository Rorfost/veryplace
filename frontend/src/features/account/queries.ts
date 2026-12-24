import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { USERNAME_KEY } from "@/lib/query-client";

export type UsernameDetails = ApiAnswer<"get", "/accounts/me/username">;

/** A suggestion for the first username, or when the next change is possible. */
export function useUsernameDetails() {
    return useQuery<UsernameDetails, ApiError>({
        queryKey: USERNAME_KEY,
        queryFn: ({ signal }) => api.get("/accounts/me/username", { signal }),
    });
}

export const usernameCheckKey = (username: string) => [
    "username-availability",
    username,
];
