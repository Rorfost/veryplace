import type {
    FieldError as FormFieldError,
    UseFormRegisterReturn,
} from "react-hook-form";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { PasswordInput } from "@/components/ui/password-input";
import {
    ForgotPasswordButton,
    PasswordLinkResult,
    usePasswordLink,
} from "./password-link";

type CurrentPasswordFieldProps = UseFormRegisterReturn & {
    autoFocus?: boolean;
    error?: FormFieldError;
};

/** Before a change that could lock the owner out, such as a new password or email. */
export function CurrentPasswordField({
    error,
    ...input
}: CurrentPasswordFieldProps) {
    const link = usePasswordLink();

    return (
        <Field invalid={error !== undefined}>
            <div className="flex items-baseline justify-between gap-4">
                <FieldLabel>Current password</FieldLabel>
                <ForgotPasswordButton link={link} />
            </div>
            <PasswordInput autoComplete="current-password" {...input} />
            <FieldError>{error?.message}</FieldError>
            <PasswordLinkResult link={link} />
        </Field>
    );
}

/** Tells password managers which account the passwords in this form belong to. */
export function AccountForPasswordManager({ email }: { email: string }) {
    return (
        <input
            type="text"
            name="username"
            autoComplete="username"
            value={email}
            readOnly
            hidden
        />
    );
}
