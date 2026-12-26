import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { lockSecret } from "../secret-lock";
import { SECRETS_KEY } from "./queries";
import { type SecretValues, toNewSecret } from "./schemas";

/**
 * Locks the secret here in the browser, and sends only the locked text. The answer is the complete
 * link with the key. It exists only here, so never save, log or send it.
 */
export function useCreateSecret() {
    const queryClient = useQueryClient();

    return useMutation<string, ApiError, SecretValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: async ({ secret, ...values }) => {
            const { encryptedText, key } = await lockSecret(secret);
            const { url } = await api.post(
                "/secrets",
                toNewSecret(encryptedText, values),
            );

            return `${url}#${key}`;
        },
        onSuccess: () =>
            void queryClient.invalidateQueries({ queryKey: SECRETS_KEY }),
    });
}

export function useDeleteSecret(secretId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () =>
            api.delete(withIds("/secrets/{secretId}", { secretId })),
        onSuccess: () =>
            queryClient.invalidateQueries({ queryKey: SECRETS_KEY }),
    });
}
