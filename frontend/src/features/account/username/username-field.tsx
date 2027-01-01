import type {
    FieldError as FormFieldError,
    UseFormRegisterReturn,
} from "react-hook-form";
import { CheckIcon } from "lucide-react";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Spinner } from "@/components/ui/spinner";
import { USERNAME_RULE, usernameSchema } from "../schemas";
import type { UsernameCheck } from "./use-username-check";

/** The same words as in the backend. */
export const NOT_AVAILABLE =
    "This username is not available. Choose another one.";

type UsernameFieldProps = UseFormRegisterReturn & {
    /** What the user has typed so far. */
    typed: string;
    /** Without it, the field says nothing about the name. */
    check?: UsernameCheck;
    error?: FormFieldError;
    /** A name that is already known. Without it, the input stays empty until React is ready. */
    defaultValue?: string;
    /** Next to the input. */
    button?: React.ReactNode;
};

/** Says while the user types if the username is free, and what other people will see. */
export function UsernameField({
    typed,
    check,
    error,
    button,
    ...input
}: UsernameFieldProps) {
    const username = usernameSchema.safeParse(typed).data;

    return (
        <Field invalid={error !== undefined || check === "not available"}>
            <FieldLabel>Username</FieldLabel>
            <div className="flex gap-2">
                <Input
                    autoComplete="off"
                    autoCapitalize="none"
                    autoCorrect="off"
                    spellCheck={false}
                    // Shows what we save. A capital letter becomes a small one.
                    className="lowercase"
                    {...input}
                />
                {button}
            </div>

            {/* Always there, because screen readers only notice a change inside it. */}
            <div role="status" className="empty:-mt-2">
                {check && !error && (
                    <CheckResult check={check} username={username} />
                )}
            </div>

            <FieldError>{error?.message}</FieldError>

            <PublicAddress username={username} />
        </Field>
    );
}

function CheckResult({
    check,
    username,
}: {
    check: UsernameCheck;
    username?: string;
}) {
    switch (check) {
        case "wrong format":
            return <FieldDescription>{USERNAME_RULE}</FieldDescription>;

        case "checking":
            return (
                // Screen readers wait for the result.
                <FieldDescription
                    aria-hidden="true"
                    className="flex items-center gap-1.5"
                >
                    <Spinner className="size-4" />
                    Checking…
                </FieldDescription>
            );

        case "free":
            return (
                <FieldDescription className="flex gap-1.5 text-success">
                    <CheckIcon
                        aria-hidden="true"
                        strokeWidth={2.5}
                        className="mt-0.5 size-4 shrink-0"
                    />
                    <span className="wrap-anywhere">{username} is free</span>
                </FieldDescription>
            );

        case "not available":
            return <FieldError role={undefined}>{NOT_AVAILABLE}</FieldError>;

        case "unknown":
            return (
                <FieldDescription>
                    We could not check this username. You can still try it.
                </FieldDescription>
            );
    }
}

/** The page does not exist yet, but the username already decides its address. */
export function PublicAddress({ username }: { username?: string }) {
    return (
        <FieldDescription>
            Everyone can see your username. It is also the address of your
            public profile, when you turn it on:{" "}
            <span className="font-medium wrap-anywhere text-foreground">
                /u/{username ?? "…"}
            </span>
        </FieldDescription>
    );
}
