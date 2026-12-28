import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { z } from "zod";
import { passwordSchema } from "@/features/account/schemas";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { ADMIN_ACCESS_KEY, FORGET_AT_ONCE } from "@/lib/query-client";

type AdminAccess = ApiAnswer<"get", "/admin/access">;

/** The clock of the computer can be wrong, so we never ask more often than this. */
const SHORTEST_WAIT_IN_MILLISECONDS = 10_000;

/** If the admin area is open in this browser. It asks again when the area should lock by itself. */
export function useAdminAccess() {
    return useQuery<AdminAccess, ApiError>({
        queryKey: ADMIN_ACCESS_KEY,
        queryFn: ({ signal }) => api.get("/admin/access", { signal }),
        refetchOnWindowFocus: "always",
        refetchInterval: ({ state }) =>
            state.data?.openUntil
                ? Math.max(
                      Date.parse(state.data.openUntil) - Date.now(),
                      SHORTEST_WAIT_IN_MILLISECONDS,
                  )
                : false,
        // Nothing of the area may stay on the screen, also when another window is in front.
        refetchIntervalInBackground: true,
    });
}

export const openAdminAreaSchema = z.object({
    password: passwordSchema,
    // Most apps show it as "123 456".
    code: z
        .string()
        .transform((code) => code.replaceAll(/\s/g, ""))
        .pipe(z.string().regex(/^\d{6}$/, "Enter the 6 digits from your app.")),
});

export type OpenAdminAreaValues = z.infer<typeof openAdminAreaSchema>;

export function useOpenAdminArea() {
    const queryClient = useQueryClient();

    return useMutation<AdminAccess, ApiError, OpenAdminAreaValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/admin/access", values),
        onSuccess: (access) =>
            queryClient.setQueryData(ADMIN_ACCESS_KEY, access),
    });
}

export function useLockAdminArea() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError>({
        mutationFn: () => api.delete("/admin/access"),
        onSuccess: () =>
            queryClient.setQueryData<AdminAccess>(ADMIN_ACCESS_KEY, {
                openUntil: null,
            }),
    });
}
