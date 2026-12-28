import type { ApiError } from "@/lib/api-client";

/**
 * The link from the email is old, used or not complete. The backend says the same for all of them,
 * except for a code that is too long.
 */
const INVALID_LINK: ApiError["code"][] = [
    "INVALID_VERIFICATION_LINK",
    "INVALID_RESET_LINK",
    "INVALID_EMAIL_CHANGE_LINK",
    "INVALID_UNDO_LINK",
    "INVALID_RESTORE_LINK",
];

export function isInvalidLink(error: ApiError | null) {
    return (
        error !== null &&
        (INVALID_LINK.includes(error.code) ||
            error.fieldErrors.some(({ field }) => field === "token"))
    );
}
