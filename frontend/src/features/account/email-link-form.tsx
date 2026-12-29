"use client";

import type { UseMutationResult } from "@tanstack/react-query";
import type { UseFormReturn } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import type { ApiError } from "@/lib/api-client";
import { showServerError } from "@/lib/form-errors";
import { EmailField } from "./form-parts";
import type { EmailValues } from "./schemas";

type EmailLinkFormProps = {
    form: UseFormReturn<EmailValues>;
    sendLink: UseMutationResult<void, ApiError, string>;
    onSent: (email: string) => void;
};

/** Asks for an email address and sends a link to it. Then "CheckEmail" takes its place. */
export function EmailLinkForm({ form, sendLink, onSent }: EmailLinkFormProps) {
    const { errors } = form.formState;

    const submit = form.handleSubmit(({ email }) =>
        sendLink.mutate(email, {
            onSuccess: () => onSent(email),
            onError: (error) =>
                showServerError(form, error, { NO_ACCOUNT: "email" }),
        }),
    );

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <EmailField error={errors.email} {...form.register("email")} />

            <Button type="submit" loading={sendLink.isPending}>
                Send link
            </Button>
        </Form>
    );
}
