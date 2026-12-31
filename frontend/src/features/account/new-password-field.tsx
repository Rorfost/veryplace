import type {
    FieldError as FormFieldError,
    UseFormRegisterReturn,
} from "react-hook-form";
import { cn } from "cn";
import { CheckIcon, CircleIcon } from "lucide-react";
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
            <div className="flex items-baseline justify-between gap-4">
                <FieldLabel>{label}</FieldLabel>

                {!error && (
                    <PasswordRule
                        isMet={newPasswordSchema.safeParse(password).success}
                    />
                )}
            </div>
            <PasswordInput autoComplete="new-password" {...input} />
            <FieldError>{error?.message}</FieldError>
        </Field>
    );
}

/** The only rule for a password. The circle becomes a check when the password is long enough. */
function PasswordRule({ isMet }: { isMet: boolean }) {
    const Icon = isMet ? CheckIcon : CircleIcon;

    return (
        <FieldDescription
            className={cn(
                "flex items-center gap-1.5 transition-colors motion-reduce:transition-none",
                isMet && "text-success",
            )}
        >
            <Icon
                aria-hidden="true"
                strokeWidth={2.5}
                className={cn("shrink-0", isMet ? "size-4" : "mx-0.5 size-3")}
            />
            At least 6 characters
        </FieldDescription>
    );
}
