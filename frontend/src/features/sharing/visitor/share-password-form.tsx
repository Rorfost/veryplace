"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form } from "@/components/ui/form";
import { PasswordInput } from "@/components/ui/password-input";
import type { ApiError } from "@/lib/api-client";
import { showServerError } from "@/lib/form-errors";

const passwordSchema = z.object({
    password: z
        .string()
        .min(1, "Enter the password.")
        .max(72, "This password is too long."),
});

type PasswordValues = z.infer<typeof passwordSchema>;

type SharePasswordFormProps = {
    buttonText: string;
    isPending: boolean;
    open: (
        values: PasswordValues,
        options: { onError: (error: ApiError) => void },
    ) => void;
};

export function SharePasswordForm({
    buttonText,
    isPending,
    open,
}: SharePasswordFormProps) {
    const form = useForm<PasswordValues>({
        resolver: zodResolver(passwordSchema),
        defaultValues: { password: "" },
    });
    const { errors } = form.formState;

    const submit = form.handleSubmit((values) =>
        open(values, {
            onError: (error) =>
                showServerError(form, error, {
                    WRONG_SHARE_PASSWORD: "password",
                }),
        }),
    );

    return (
        <Form form={form} onSubmit={submit} className="w-full max-w-md">
            {errors.root?.server && (
                <Alert variant="error">{errors.root.server.message}</Alert>
            )}

            <Field invalid={errors.password !== undefined}>
                <FieldLabel>Password</FieldLabel>
                <PasswordInput
                    // Not the password of an account, so the browser must not fill it in.
                    autoComplete="off"
                    {...form.register("password")}
                />
                <FieldError>{errors.password?.message}</FieldError>
            </Field>

            <Button
                type="submit"
                size="lg"
                loading={isPending}
                className="self-start"
            >
                {buttonText}
            </Button>
        </Form>
    );
}
