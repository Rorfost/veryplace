"use client";

import Link from "next/link";
import { Controller, useWatch, type UseFormReturn } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { PasswordInput } from "@/components/ui/password-input";
import { showServerError } from "@/lib/form-errors";
import { FormError, OrLine, textLink } from "./form-parts";
import { GoogleButton } from "./google-button";
import { useResendVerification } from "./mutations";
import type { LoginValues } from "./schemas";

type LoginFormProps = {
    form: UseFormReturn<LoginValues>;
    isPending: boolean;
    isDone: boolean;
    googleError?: React.ReactNode;
    onSubmit: (event: React.FormEvent) => void;
    onPasswordVisibilityChange: (isVisible: boolean) => void;
    /** Runs after we sent a new link to a user who has not confirmed the email yet. */
    onNewLinkSent: (email: string) => void;
};

export function LoginForm({
    form,
    isPending,
    isDone,
    googleError,
    onSubmit,
    onPasswordVisibilityChange,
    onNewLinkSent,
}: LoginFormProps) {
    const { errors } = form.formState;
    const serverError = errors.root?.server;

    const keepLoggedIn = useWatch({
        control: form.control,
        name: "keepLoggedIn",
    });

    return (
        <form
            noValidate
            onSubmit={onSubmit}
            onChange={() => form.clearErrors("root")}
            className="flex flex-col gap-5"
        >
            {googleError}

            {serverError?.type === "EMAIL_NOT_CONFIRMED" ? (
                <EmailNotConfirmed form={form} onNewLinkSent={onNewLinkSent} />
            ) : (
                <FormError>{serverError?.message}</FormError>
            )}

            <Field invalid={errors.email !== undefined}>
                <FieldLabel>Email</FieldLabel>
                <Input
                    type="email"
                    autoComplete="username"
                    {...form.register("email")}
                />
                <FieldError>{errors.email?.message}</FieldError>
            </Field>

            <Field invalid={errors.password !== undefined}>
                <div className="flex items-baseline justify-between gap-4">
                    <FieldLabel>Password</FieldLabel>
                    <Link href="/forgot-password" className={textLink}>
                        Forgot password?
                    </Link>
                </div>
                <PasswordInput
                    autoComplete="current-password"
                    onVisibilityChange={onPasswordVisibilityChange}
                    {...form.register("password")}
                />
                <FieldError>{errors.password?.message}</FieldError>
            </Field>

            <Field className="-my-2">
                <FieldLabel className="flex min-h-11 cursor-pointer items-center gap-3 font-normal">
                    <Controller
                        control={form.control}
                        name="keepLoggedIn"
                        render={({ field: { value, onChange } }) => (
                            <Checkbox
                                checked={value}
                                onCheckedChange={onChange}
                            />
                        )}
                    />
                    Keep me logged in for 30 days
                </FieldLabel>
            </Field>

            <Button type="submit" loading={isPending || isDone}>
                {isDone ? "Opening VeryPlace…" : "Log in"}
            </Button>

            <OrLine />
            <GoogleButton keepLoggedIn={keepLoggedIn} />
        </form>
    );
}

/** The password is right, but the user has not opened the link from the sign-up. */
function EmailNotConfirmed({
    form,
    onNewLinkSent,
}: Pick<LoginFormProps, "form" | "onNewLinkSent">) {
    const resend = useResendVerification();

    function sendNewLink() {
        const email = form.getValues("email").trim();

        resend.mutate(email, {
            onSuccess: () => onNewLinkSent(email),
            onError: (error) => showServerError(form, error),
        });
    }

    return (
        <FormError>
            <p>{form.formState.errors.root?.server?.message}</p>

            <Button
                variant="outline"
                size="sm"
                loading={resend.isPending}
                onClick={sendNewLink}
                className="mt-2 self-start"
            >
                Send a new link
            </Button>
        </FormError>
    );
}
