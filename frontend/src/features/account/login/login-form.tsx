"use client";

import { Suspense } from "react";
import Link from "next/link";
import { cn } from "cn";
import { Controller, useWatch, type UseFormReturn } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { PasswordInput } from "@/components/ui/password-input";
import { AgreementNote } from "@/features/legal/agreement-note";
import { showServerError } from "@/lib/form-errors";
import { EmailField, OrLine, textLink } from "../form-parts";
import { GoogleButton } from "../google-button";
import { useResendVerification } from "../mutations";
import type { LoginValues } from "../schemas";

type LoginFormProps = {
    nextPage?: Promise<string>;
    form: UseFormReturn<LoginValues>;
    isPending: boolean;
    isDone: boolean;
    googleError?: React.ReactNode;
    onSubmit: (event: React.FormEvent) => void;
    /** Runs after we sent a new link to a user who has not confirmed the email yet. */
    onNewLinkSent: (email: string) => void;
};

export function LoginForm({
    nextPage,
    form,
    isPending,
    isDone,
    googleError,
    onSubmit,
    onNewLinkSent,
}: LoginFormProps) {
    const { errors } = form.formState;
    const serverError = errors.root?.server;

    const keepLoggedIn = useWatch({
        control: form.control,
        name: "keepLoggedIn",
    });

    return (
        <Form form={form} onSubmit={onSubmit} className="gap-4 short:gap-3">
            {googleError}

            {serverError?.type === "EMAIL_NOT_CONFIRMED" ? (
                <EmailNotConfirmed form={form} onNewLinkSent={onNewLinkSent} />
            ) : (
                <FormError>{serverError?.message}</FormError>
            )}

            <EmailField error={errors.email} {...form.register("email")} />

            <Field invalid={errors.password !== undefined}>
                <div className="flex items-baseline justify-between gap-4">
                    <FieldLabel>Password</FieldLabel>
                    <Link
                        href="/forgot-password"
                        className={cn(
                            textLink,
                            // An invisible area makes it easy to tap.
                            "relative after:absolute after:inset-x-0 after:-top-3.5 after:-bottom-1.5",
                        )}
                    >
                        Forgot password?
                    </Link>
                </div>
                <PasswordInput
                    autoComplete="current-password"
                    {...form.register("password")}
                />
                <FieldError>{errors.password?.message}</FieldError>
            </Field>

            <Field className="-my-2">
                <FieldLabel className="flex min-h-control cursor-pointer items-center gap-3 font-normal">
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
            <Suspense fallback={<GoogleButton keepLoggedIn={keepLoggedIn} />}>
                <GoogleButton keepLoggedIn={keepLoggedIn} nextPage={nextPage} />
            </Suspense>

            {/* Somebody without an account gets one from the button of Google. */}
            <AgreementNote action="With a new account" />
        </Form>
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
