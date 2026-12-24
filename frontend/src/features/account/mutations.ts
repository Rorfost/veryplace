import { useMutation } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type {
    ConfirmEmailValues,
    LoginValues,
    ResetPasswordValues,
    SignUpValues,
} from "./schemas";

/** TanStack Query keeps what was sent for five minutes. A password must not stay that long. */
const FORGET_AT_ONCE = 0;

export function useLogin() {
    return useMutation<void, ApiError, LoginValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/auth/login", values),
    });
}

/** Also works when the login has already ended. */
export function useLogOut() {
    return useMutation<void, ApiError>({
        mutationFn: () => api.post("/auth/logout"),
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

/** Sends a link to choose a new password. The answer is the same when there is no account. */
export function useForgotPassword() {
    return useMutation<void, ApiError, string>({
        mutationFn: (email) => api.post("/auth/forgot-password", { email }),
    });
}

/** Needs the code from the link in the email. It logs the user out on all devices. */
export function useResetPassword() {
    return useMutation<void, ApiError, ResetPasswordValues & { token: string }>(
        {
            gcTime: FORGET_AT_ONCE,
            mutationFn: (values) => api.post("/auth/reset-password", values),
        },
    );
}
