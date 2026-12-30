import { useMutation, useQueryClient } from "@tanstack/react-query";
import { TASKS_KEY } from "@/features/tasks/queries";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { openFreshPage } from "@/lib/fresh-page";
import { closePrivateStorage, saveOpenTexts } from "@/lib/private-storage";
import {
    ACCOUNT_KEY,
    EMAIL_CHANGE_KEY,
    FORGET_AT_ONCE,
    SECURITY_EVENTS_KEY,
    SESSIONS_KEY,
    SETTINGS_KEY,
    USERNAME_KEY,
} from "@/lib/query-client";
import { markThemeAsSaved, type Theme } from "@/lib/theme";
import type { OwnerProof } from "./owner-proof-form";
import {
    type EmailChange,
    type Settings,
    usernameCheckKey,
    type UsernameDetails,
} from "./queries";
import type {
    ChangeEmailValues,
    ChangePasswordValues,
    ConfirmEmailValues,
    LoginValues,
    ProfileValues,
    ResetPasswordValues,
    SignUpValues,
    UsernameValues,
} from "./schemas";
import type { Account } from "./session/login-state";
import { tellOtherTabsAboutLogout } from "./session/logout-signal";

export function useLogin() {
    return useMutation<void, ApiError, LoginValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/auth/login", values),
    });
}

/** Works in the same way for a new email and a used one, so nobody can find out who has an account. */
export function useSignUp() {
    return useMutation<void, ApiError, SignUpValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/auth/signup", values),
    });
}

/** Sends a new link to confirm the email. The backend sends at most one per minute. */
export function useResendVerification() {
    return useMutation<void, ApiError, string>({
        mutationFn: (email) => api.post("/auth/resend-verification", { email }),
    });
}

/** Needs the code from the link in the email. It does not log the user in. */
export function useConfirmEmail() {
    return useMutation<void, ApiError, ConfirmEmailValues & { token: string }>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/auth/verify-email", values),
    });
}

/** Sends a link to choose a new password. It fails with "NO_ACCOUNT" when nobody uses this email. */
export function useForgotPassword() {
    return useMutation<void, ApiError, string>({
        mutationFn: (email) => api.post("/auth/forgot-password", { email }),
    });
}

/** The addresses that save a new password for someone with a link from an email. */
export type NewPasswordAddress =
    "/auth/reset-password" | "/auth/undo-email-change";

/** Needs the code from the link in the email. It logs the user out on all devices. */
export function useNewPasswordByLink(address: NewPasswordAddress) {
    return useMutation<void, ApiError, ResetPasswordValues & { token: string }>(
        {
            gcTime: FORGET_AT_ONCE,
            mutationFn: (values) => api.post(address, values),
        },
    );
}

/** Needs the code from the link in the email. It does not log the user in. */
export function useRestoreAccount() {
    return useMutation<void, ApiError, string>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (token) => api.post("/auth/restore-account", { token }),
    });
}

/** After it, this device can download all data for 10 minutes. */
export function useConfirmDataDownload() {
    const queryClient = useQueryClient();

    return useMutation<unknown, ApiError, OwnerProof>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (proof) => api.post("/accounts/me/export", proof),
        onSuccess: () => {
            // The download is a new entry in it.
            void queryClient.invalidateQueries({
                queryKey: SECURITY_EVENTS_KEY,
            });
        },
    });
}

/** Logs the user out everywhere, and opens a page that says how to come back. */
export function useDeleteAccount() {
    return useMutation<unknown, ApiError, OwnerProof>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: async (proof) => {
            // After a restore, the last words of a note must be there too.
            await saveOpenTexts();

            return api.post("/accounts/me/deletion", proof);
        },
        onSuccess: () => {
            closePrivateStorage();
            tellOtherTabsAboutLogout();
            openFreshPage("/account-deleted");
        },
    });
}

/** Only this device stays logged in. It gets a new session. */
export function useChangePassword() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, ChangePasswordValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.patch("/accounts/me/password", values),
        onSuccess: () => {
            void queryClient.invalidateQueries({ queryKey: SESSIONS_KEY });
            // A new password also cancels a new email that waits.
            void queryClient.invalidateQueries({ queryKey: EMAIL_CHANGE_KEY });
        },
    });
}

/** Sends a link to the new email. The answer is the same when another account already uses it. */
export function useChangeEmail() {
    const queryClient = useQueryClient();

    return useMutation<EmailChange, ApiError, ChangeEmailValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/accounts/me/email-change", values),

        onSuccess: async (change) => {
            await queryClient.cancelQueries({ queryKey: EMAIL_CHANGE_KEY });
            queryClient.setQueryData(EMAIL_CHANGE_KEY, change);
        },

        onError: async (error) => {
            // The user changed it on another device.
            if (error.code === "EMAIL_CHANGED_RECENTLY") {
                await queryClient.invalidateQueries({ queryKey: ACCOUNT_KEY });
            }
        },
    });
}

export function useCancelEmailChange() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError>({
        mutationFn: () => api.delete("/accounts/me/email-change"),
        onSuccess: async () => {
            await queryClient.cancelQueries({ queryKey: EMAIL_CHANGE_KEY });
            queryClient.setQueryData<EmailChange>(EMAIL_CHANGE_KEY, {
                newEmail: null,
                nextChangeAt: null,
            });
        },
    });
}

/** Needs the code from the link in the email, and a login to the account that asked for it. */
export function useConfirmNewEmail() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, string>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (token) =>
            api.post("/auth/confirm-email-change", { token }),
        onSuccess: () => {
            void queryClient.invalidateQueries({ queryKey: ACCOUNT_KEY });
        },
    });
}

/** Logs out one other device. Ends when the list of devices is new. */
export function useLogOutDevice() {
    const refreshDevices = useRefreshDevices();

    return useMutation<void, ApiError, string>({
        mutationFn: (sessionId) =>
            api.delete(withIds("/sessions/{sessionId}", { sessionId })),
        onSettled: refreshDevices,
    });
}

/** Logs out all other devices. Ends when the list of devices is new. */
export function useLogOutOtherDevices() {
    const refreshDevices = useRefreshDevices();

    return useMutation<void, ApiError>({
        mutationFn: () => api.delete("/sessions/others"),
        onSettled: refreshDevices,
    });
}

function useRefreshDevices() {
    const queryClient = useQueryClient();

    return (_: unknown, error: ApiError | null) => {
        const refreshed = queryClient.invalidateQueries({
            queryKey: SESSIONS_KEY,
        });

        // Without internet the list needs seconds to fail, and the message must not wait for it.
        return error ? undefined : refreshed;
    };
}

/** Changes the account of the user who is logged in. The whole app shows the new name at once. */
export function useUpdateAccount() {
    const queryClient = useQueryClient();
    const accountQuery = { queryKey: ACCOUNT_KEY, exact: true };

    return useMutation<Account, ApiError, ProfileValues>({
        mutationFn: (values) => api.patch("/accounts/me", values),
        onSuccess: async (changed) => {
            // An answer that is still on its way may have the old name.
            await queryClient.cancelQueries(accountQuery);
            queryClient.setQueryData(ACCOUNT_KEY, changed);
        },
    });
}

/** Saves a square photo. The whole app shows it at once. */
export function useSavePhoto() {
    const showPhoto = useShowPhoto();

    return useMutation<{ url: string }, Error, Promise<File>>({
        mutationFn: async (photo) =>
            api.upload("/accounts/me/photo", await photo),
        onSuccess: ({ url }) => showPhoto(url),
    });
}

export function useRemovePhoto() {
    const showPhoto = useShowPhoto();

    return useMutation<void, ApiError>({
        mutationFn: () => api.delete("/accounts/me/photo"),
        onSuccess: () => showPhoto(null),
    });
}

function useShowPhoto() {
    const queryClient = useQueryClient();

    return async (photoUrl: string | null) => {
        // An answer that is still on its way may have the old photo.
        await queryClient.cancelQueries({ queryKey: ACCOUNT_KEY, exact: true });

        queryClient.setQueryData<Account>(
            ACCOUNT_KEY,
            (account) => account && { ...account, photoUrl },
        );
    };
}

/** Chooses the first username, or changes it. The whole app shows the new one at once. */
export function useChangeUsername() {
    const queryClient = useQueryClient();

    return useMutation<UsernameDetails, ApiError, UsernameValues>({
        mutationFn: (values) => api.patch("/accounts/me/username", values),

        onSuccess: async (changed) => {
            // Also stops USERNAME_KEY, because it starts with the same words.
            await queryClient.cancelQueries({ queryKey: ACCOUNT_KEY });

            queryClient.setQueryData(USERNAME_KEY, changed);
            queryClient.setQueryData<Account>(
                ACCOUNT_KEY,
                (account) =>
                    account && { ...account, username: changed.username },
            );
        },

        onError: async (error, { username }) => {
            // Someone was faster, so the last check is wrong now.
            if (error.code === "USERNAME_TAKEN") {
                queryClient.setQueryData(usernameCheckKey(username), {
                    available: false,
                });
            }

            // The user changed it on another device.
            if (error.code === "USERNAME_CHANGED_RECENTLY") {
                await queryClient.invalidateQueries({ queryKey: ACCOUNT_KEY });
            }
        },
    });
}

/** One after the other. Otherwise an older choice could arrive last and stay. */
const ONE_CHANGE_OF_SETTINGS = { id: "settings" };

export const SAVE_THEME_KEY = [...SETTINGS_KEY, "theme"];

/** Saves the theme in the account, so the other devices of the user get it too. */
export function useSaveTheme() {
    const queryClient = useQueryClient();

    return useMutation<Settings, ApiError, Theme>({
        mutationKey: SAVE_THEME_KEY,
        scope: ONE_CHANGE_OF_SETTINGS,
        mutationFn: (theme) => api.patch("/accounts/me/settings", { theme }),

        onSuccess: async (changed, theme) => {
            // An answer that is still on its way may have the old theme.
            await queryClient.cancelQueries({ queryKey: SETTINGS_KEY });

            markThemeAsSaved(theme);
            queryClient.setQueryData(SETTINGS_KEY, changed);
        },
    });
}

/** The menu and the pages for developers follow the account, so it loads again. */
export function useSaveDeveloperMode() {
    const queryClient = useQueryClient();

    return useMutation<Settings, ApiError, boolean>({
        scope: ONE_CHANGE_OF_SETTINGS,
        mutationFn: (developerMode) =>
            api.patch("/accounts/me/settings", { developerMode }),

        onSuccess: async (changed) => {
            await queryClient.cancelQueries({ queryKey: SETTINGS_KEY });

            queryClient.setQueryData(SETTINGS_KEY, changed);
            queryClient.setQueryData<Account>(
                ACCOUNT_KEY,
                (account) =>
                    account && {
                        ...account,
                        isDeveloper: changed.developerMode,
                    },
            );
        },
    });
}

/** Reminders and due dates move to the new time zone, and the backend does that at once. */
export function useSaveTimeZone() {
    const queryClient = useQueryClient();

    return useMutation<Settings, ApiError, string>({
        scope: ONE_CHANGE_OF_SETTINGS,
        mutationFn: (timeZone) =>
            api.patch("/accounts/me/settings", { timeZone }),

        onSuccess: async (changed) => {
            // An answer that is still on its way may have the old time zone.
            await queryClient.cancelQueries({ queryKey: SETTINGS_KEY });

            queryClient.setQueryData(SETTINGS_KEY, changed);
            void queryClient.invalidateQueries({ queryKey: TASKS_KEY });
        },
    });
}
