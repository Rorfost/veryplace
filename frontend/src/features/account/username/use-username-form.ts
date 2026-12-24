import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { showServerError } from "@/lib/form-errors";
import { useChangeUsername } from "../mutations";
import { usernameFormSchema, type UsernameValues } from "../schemas";
import { useUsernameCheck } from "./use-username-check";
import { NOT_AVAILABLE } from "./username-field";

/** For the first choice and for a later change. "firstValue" is a name that the user can have. */
export function useUsernameForm(firstValue: string, onSaved?: () => void) {
    const change = useChangeUsername();

    const form = useForm<UsernameValues>({
        resolver: zodResolver(usernameFormSchema),
        // It can arrive later, but it never replaces what the user types.
        values: { username: firstValue },
        resetOptions: { keepDirtyValues: true },
    });

    const typed = useWatch({ control: form.control, name: "username" });
    const check = useUsernameCheck(typed, firstValue);

    const submit = form.handleSubmit((values) => {
        if (check === "not available") {
            form.setError(
                "username",
                { message: NOT_AVAILABLE },
                { shouldFocus: true },
            );
            return;
        }

        change.mutate(values, {
            onSuccess: () => {
                form.reset(values);
                onSaved?.();
            },
            onError: (error) =>
                showServerError(form, error, { USERNAME_TAKEN: "username" }),
        });
    });

    return { form, typed, check, submit, change };
}
