import type {
    FieldError as FormFieldError,
    UseFormRegisterReturn,
} from "react-hook-form";
import { GoogleAdvisory } from "@/components/google-advisory";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";

type TargetUrlFieldProps = UseFormRegisterReturn & {
    error?: FormFieldError;
    /** After a click on a button that opened the form. */
    autoFocus?: boolean;
    children?: React.ReactNode;
};

/** The page that a short link opens. */
export function TargetUrlField({
    error,
    children,
    ...input
}: TargetUrlFieldProps) {
    return (
        <Field invalid={error !== undefined}>
            <FieldLabel>Long address</FieldLabel>
            <Input
                // Not "url", because a browser would then ask for "https://".
                type="text"
                inputMode="url"
                autoComplete="off"
                autoCapitalize="none"
                autoCorrect="off"
                spellCheck={false}
                placeholder="example.com/a-very-long-address"
                {...input}
            />
            <FieldError>{error?.message}</FieldError>
            {error?.type === "LINK_TARGET_DANGEROUS" && <GoogleAdvisory />}
            {children && <FieldDescription>{children}</FieldDescription>}
        </Field>
    );
}
