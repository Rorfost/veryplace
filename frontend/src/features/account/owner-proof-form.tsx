import { zodResolver } from "@hookform/resolvers/zod";
import type { UseMutationResult } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import type { ApiError } from "@/lib/api-client";
import type { components } from "@/lib/api-types";
import { showServerError } from "@/lib/form-errors";
import { passwordSchema } from "./schemas";
import { useAccount } from "./session/login-watcher";
import {
    AccountForPasswordManager,
    CurrentPasswordField,
} from "./settings/current-password-field";

export type OwnerProof = components["schemas"]["ConfirmOwnerRequest"];

type OwnerProofFormProps = {
    /** What happens after the proof, such as "Delete my account". */
    button: string;
    isDestructive?: boolean;
    /** Not when the form was on the page from the start. */
    autoFocus?: boolean;
    send: UseMutationResult<unknown, ApiError, OwnerProof>;
    onDone?: () => void;
    /** The way back, next to the button. */
    cancel: React.ReactNode;
};

/**
 * Before something that only the owner may do. People who only log in with Google have no password,
 * so they type their username. It is no secret, but nobody does it by mistake.
 */
export function OwnerProofForm({
    button,
    isDestructive,
    autoFocus,
    send,
    onDone,
    cancel,
}: OwnerProofFormProps) {
    const { email, username, hasPassword } = useAccount();

    const form = useForm({
        resolver: zodResolver(
            z.object({
                proof: hasPassword
                    ? passwordSchema
                    : z.string().trim().min(1, "Type your username."),
            }),
        ),
        defaultValues: { proof: "" },
    });

    const { errors } = form.formState;
    const input = { autoFocus, ...form.register("proof") };

    const submit = form.handleSubmit(({ proof }) =>
        send.mutate(
            hasPassword ? { currentPassword: proof } : { username: proof },
            {
                onSuccess: onDone,
                onError: (error) =>
                    showServerError(form, error, {
                        WRONG_CURRENT_PASSWORD: "proof",
                        WRONG_USERNAME: "proof",
                    }),
            },
        ),
    );

    return (
        <Form form={form} onSubmit={submit} className="max-w-md">
            <FormError>{errors.root?.server?.message}</FormError>

            {hasPassword ? (
                <>
                    <AccountForPasswordManager email={email} />
                    <CurrentPasswordField error={errors.proof} {...input} />
                </>
            ) : (
                <Field invalid={errors.proof !== undefined}>
                    <FieldLabel>Your username</FieldLabel>
                    <Input
                        autoComplete="off"
                        autoCapitalize="none"
                        spellCheck={false}
                        {...input}
                    />
                    <FieldDescription>
                        Type{" "}
                        <strong translate="no" className="text-foreground">
                            {username}
                        </strong>
                        , so this never happens by mistake.
                    </FieldDescription>
                    <FieldError>{errors.proof?.message}</FieldError>
                </Field>
            )}

            <div className="flex flex-wrap gap-3">
                <Button
                    type="submit"
                    variant={isDestructive ? "destructive" : "default"}
                    // Also after it worked, until the next page is there.
                    loading={send.isPending || send.isSuccess}
                >
                    {button}
                </Button>
                {cancel}
            </div>
        </Form>
    );
}
