import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { usernameCheckKey } from "../queries";
import { usernameSchema } from "../schemas";

/** The backend allows 100 checks in 10 minutes, so not every letter gets its own check. */
const WAIT_AFTER_LAST_LETTER = 400;

/** Long enough for a user who goes back and forth between two names. */
const REMEMBER_ANSWER_FOR = 30_000;

export type UsernameCheck =
    | "wrong format"
    | "checking"
    | "free"
    | "not available"
    /** The check did not work. Saving still can. */
    | "unknown";

/** Checks what the user types. "freeName" needs no check, because the backend has just given it to us. */
export function useUsernameCheck(
    typed: string,
    freeName: string,
): UsernameCheck {
    const { success: isFormatRight, data: username = "" } =
        usernameSchema.safeParse(typed);
    const needsCheck = isFormatRight && username !== freeName;

    const settledUsername = useSettled(username, WAIT_AFTER_LAST_LETTER);
    const isTyping = username !== settledUsername;

    const check = useQuery<
        ApiAnswer<"get", "/username-availability">,
        ApiError
    >({
        queryKey: usernameCheckKey(username),
        queryFn: ({ signal }) =>
            api.get("/username-availability", { query: { username }, signal }),
        enabled: needsCheck && !isTyping,
        staleTime: REMEMBER_ANSWER_FOR,
        retry: false,
    });

    if (!isFormatRight) {
        return "wrong format";
    }

    // First, because someone can also take a name that was free before.
    if (check.data) {
        return check.data.available ? "free" : "not available";
    }

    if (!needsCheck) {
        return "free";
    }

    return check.isError ? "unknown" : "checking";
}

/** Follows a value, but only when it stays the same for a moment. */
function useSettled(value: string, milliseconds: number) {
    const [settled, setSettled] = useState(value);

    useEffect(() => {
        const timer = setTimeout(() => setSettled(value), milliseconds);

        return () => clearTimeout(timer);
    }, [value, milliseconds]);

    return settled;
}
