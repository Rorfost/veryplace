import type {
    FieldError as FormFieldError,
    UseFormRegisterReturn,
} from "react-hook-form";
import { Alert } from "@/components/ui/alert";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";

/** An error that is not about one input. Without a message it shows nothing. */
export function FormError({ children }: { children: React.ReactNode }) {
    if (!children) {
        return null;
    }

    return (
        <Alert variant="error" className="motion-safe:animate-appear">
            {children}
        </Alert>
    );
}

/** Browsers save the email as the username of the account. */
export function EmailField({
    error,
    ...input
}: UseFormRegisterReturn & { error?: FormFieldError }) {
    return (
        <Field invalid={error !== undefined}>
            <FieldLabel>Email</FieldLabel>
            <Input type="email" autoComplete="username" {...input} />
            <FieldError>{error?.message}</FieldError>
        </Field>
    );
}

/** An email address inside a sentence. */
export function EmailAddress({ children }: { children: string }) {
    return (
        <strong className="font-semibold wrap-anywhere text-foreground">
            {children}
        </strong>
    );
}

/** A line with "or", between the two ways to log in. */
export function OrLine() {
    return (
        <div className="flex items-center gap-3.5 text-sm text-muted-foreground before:h-px before:flex-1 before:bg-border after:h-px after:flex-1 after:bg-border">
            or
        </div>
    );
}

export const textLink =
    "rounded-sm font-medium text-link underline decoration-1 underline-offset-4 hover:decoration-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";
