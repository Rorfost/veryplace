"use client";

import { useWatch, type UseFormReturn } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { AgreementNote } from "@/features/legal/agreement-note";
import { EmailField, OrLine } from "../form-parts";
import { GoogleButton } from "../google-button";
import { NewPasswordField } from "../new-password-field";
import type { SignUpValues } from "../schemas";

type SignUpFormProps = {
    form: UseFormReturn<SignUpValues>;
    isPending: boolean;
    onSubmit: (event: React.FormEvent) => void;
};

export function SignUpForm({ form, isPending, onSubmit }: SignUpFormProps) {
    const { errors } = form.formState;
    const password = useWatch({ control: form.control, name: "password" });

    return (
        <Form form={form} onSubmit={onSubmit} className="gap-4 short:gap-3">
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.name !== undefined}>
                <FieldLabel>Name</FieldLabel>
                <Input autoComplete="name" {...form.register("name")} />
                <FieldError>{errors.name?.message}</FieldError>
            </Field>

            <EmailField error={errors.email} {...form.register("email")} />

            <NewPasswordField
                label="Password"
                password={password}
                error={errors.password}
                {...form.register("password")}
            />

            <Button type="submit" loading={isPending}>
                Create account
            </Button>

            <OrLine />
            <GoogleButton />

            <AgreementNote action="With a new account" />
        </Form>
    );
}
