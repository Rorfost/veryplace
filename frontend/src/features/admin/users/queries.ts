import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { usePages } from "../inbox/use-pages";

/** One user in a list, with the numbers that show who uses the app a lot. */
export type UserRow = ApiAnswer<"get", "/admin/users">["items"][number];

export type User = UserRow["user"];

export type UserStatus = User["status"];

/** The account and its numbers. Never the title or the content of something private. */
export type UserDetails = ApiAnswer<"get", "/admin/users/{userId}">;

export type UserAction = UserDetails["possibleActions"][number];

export type UserFilter = {
    status: UserStatus | "ALL";
    /** The ID, or a part of the email, the name or a username. */
    search: string;
};

export type TopUsersBy = "SPACE" | "OPENS";

/** Every request about users starts with it. */
export const USERS_KEY = ["admin", "users"];

/** The newest first. They come in pages. */
export function useUsers({ status, search }: UserFilter) {
    const filter = {
        ...(status !== "ALL" && { status }),
        ...(search && { search }),
    };

    return usePages(
        [...USERS_KEY, "list", filter],
        ({ signal, cursor }) =>
            api.get("/admin/users", {
                signal,
                query: { ...filter, ...cursor },
            }),
        // The old rows stay until the new ones are here, so the page does not jump.
        { placeholderData: keepPreviousData },
    );
}

/** At most 50, because the first ones are the interesting ones. */
export function useTopUsers(by: TopUsersBy) {
    return useQuery<UserRow[], ApiError>({
        queryKey: [...USERS_KEY, "list", by],
        queryFn: ({ signal }) =>
            api.get("/admin/top-users", { signal, query: { by } }),
    });
}

export function useUser(userId: string) {
    return useQuery<UserDetails, ApiError>({
        queryKey: [...USERS_KEY, "one", userId],
        queryFn: ({ signal }) =>
            api.get(withIds("/admin/users/{userId}", { userId }), { signal }),
    });
}

export const userEventsKey = (userId: string) => [
    ...USERS_KEY,
    "security-events",
    userId,
];

/** The same list that the user sees. */
export const useSecurityEventsOf = (userId: string) =>
    usePages(userEventsKey(userId), ({ signal, cursor }) =>
        api.get(withIds("/admin/users/{userId}/security-events", { userId }), {
            signal,
            query: cursor,
        }),
    );

/** What people reported of this user, also when it is resolved. */
export const useReportCasesOf = (userId: string) =>
    usePages([...USERS_KEY, "report-cases", userId], ({ signal, cursor }) =>
        api.get(withIds("/admin/users/{userId}/report-cases", { userId }), {
            signal,
            query: cursor,
        }),
    );
