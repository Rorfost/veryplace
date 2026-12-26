import type { FieldValues, UseFormReturn } from "react-hook-form";

/**
 * Call it right before a form is sent. The function that comes back puts the saved values into the
 * form, but keeps what the user typed while the request was running.
 */
export function rememberSent<Values extends FieldValues>(
    form: UseFormReturn<Values>,
) {
    const sent = JSON.stringify(form.getValues());

    return (saved: Values) =>
        form.reset(saved, {
            keepDirtyValues: JSON.stringify(form.getValues()) !== sent,
        });
}
