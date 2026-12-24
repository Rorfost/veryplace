import type {
    FieldError as FormFieldError,
    UseFormRegisterReturn,
} from "react-hook-form";
import { cn } from "cn";
import { CheckIcon } from "lucide-react";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { PasswordInput } from "@/components/ui/password-input";
import { newPasswordSchema } from "./schemas";

type NewPasswordFieldProps = UseFormRegisterReturn & {
    label: string;
    /** What the user has typed so far. */
    password: string;
    error?: FormFieldError;
    onVisibilityChange?: (isVisible: boolean) => void;
};

/** The user types the password once and can show it, so there is no second field to repeat it. */
export function NewPasswordField({
    label,
    password,
    error,
    ...input
}: NewPasswordFieldProps) {
    return (
        <Field invalid={error !== undefined}>
            <FieldLabel>{label}</FieldLabel>
            <PasswordInput autoComplete="new-password" {...input} />

            {error ? (
                <FieldError>{error.message}</FieldError>
            ) : (
                <PasswordRule
                    isMet={newPasswordSchema.safeParse(password).success}
                />
            )}
        </Field>
    );
}

/** The only rule for a password. The check turns green when the password is long enough. */
function PasswordRule({ isMet }: { isMet: boolean }) {
    return (
        <FieldDescription
            className={cn(
                "flex items-center gap-1.5 transition-colors motion-reduce:transition-none",
                isMet && "text-success",
            )}
        >
            <CheckIcon
                aria-hidden="true"
                strokeWidth={2.5}
                className={cn("size-4 shrink-0", !isMet && "opacity-45")}
            />
            At least 6 characters
        </FieldDescription>
    );
}
