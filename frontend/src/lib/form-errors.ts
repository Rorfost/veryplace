import type { FieldValues, Path, UseFormReturn } from "react-hook-form";
import type { ApiError, ApiErrorCode } from "./api-client";

/** The backend writes these for developers, such as "is too long". */
function toSentence(message: string) {
    return `${message.charAt(0).toUpperCase()}${message.slice(1)}.`;
}

/**
 * Shows an error of the backend in the form. Errors about an input go next to it, and the first one
 * gets the focus. Any other error goes to "root.server". The type of an error is its code.
 *
 * "inputs" says which codes belong to an input, such as { LEAKED_PASSWORD: "password" }.
 */
export function showServerError<Values extends FieldValues>(
    form: UseFormReturn<Values>,
    error: ApiError,
    inputs: Partial<Record<ApiErrorCode, Path<Values>>> = {},
) {
    const input = inputs[error.code];

    if (input) {
        form.setError(
            input,
            { type: error.code, message: error.message },
            { shouldFocus: true },
        );
        return;
    }

    const names = Object.keys(form.getValues());
    const errors = error.fieldErrors.filter(
        ({ field }) => field !== undefined && names.includes(field),
    );

    if (errors.length === 0) {
        form.setError("root.server", {
            type: error.code,
            message: error.message,
        });
        return;
    }

    errors.forEach(({ field, message }, index) => {
        form.setError(
            field as Path<Values>,
            { message: toSentence(message) },
            { shouldFocus: index === 0 },
        );
    });
}
