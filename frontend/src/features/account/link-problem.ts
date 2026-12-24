import type { ApiError } from "@/lib/api-client";

/**
 * The link from the email is old, used or not complete. The backend says the same for all of them,
 * except for a code that is too long.
 */
export function isInvalidLink(error: ApiError | null) {
    return (
        error !== null &&
        (error.code === "INVALID_VERIFICATION_LINK" ||
            error.code === "INVALID_RESET_LINK" ||
            error.fieldErrors.some(({ field }) => field === "token"))
    );
}
