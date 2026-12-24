"use client";

import { useWatch, type UseFormReturn } from "react-hook-form";
import { cn } from "cn";
import { CheckIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { PasswordInput } from "@/components/ui/password-input";
import { FormError, OrLine } from "./form-parts";
import { GoogleButton } from "./google-button";
import { newPasswordSchema, type SignUpValues } from "./schemas";

type SignUpFormProps = {
    form: UseFormReturn<SignUpValues>;
    isPending: boolean;
    onSubmit: (event: React.FormEvent) => void;
};

export function SignUpForm({ form, isPending, onSubmit }: SignUpFormProps) {
    const { errors } = form.formState;

    return (
        <form
            noValidate
            onSubmit={onSubmit}
            onChange={() => form.clearErrors("root")}
            className="flex flex-col gap-5"
        >
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.name !== undefined}>
                <FieldLabel>Name</FieldLabel>
                <Input autoComplete="name" {...form.register("name")} />
                <FieldError>{errors.name?.message}</FieldError>
            </Field>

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
                <FieldLabel>Password</FieldLabel>
                <PasswordInput
                    autoComplete="new-password"
                    {...form.register("password")}
                />
                {errors.password ? (
                    <FieldError>{errors.password.message}</FieldError>
                ) : (
                    <PasswordRule form={form} />
                )}
            </Field>

            <Button type="submit" loading={isPending}>
                Create account
            </Button>

            <OrLine />
            <GoogleButton />
        </form>
    );
}

/** The only rule for a password. The check turns green when the password is long enough. */
function PasswordRule({ form }: Pick<SignUpFormProps, "form">) {
    const password = useWatch({ control: form.control, name: "password" });
    const isMet = newPasswordSchema.safeParse(password).success;

    return (
        <FieldDescription
            className={cn(
                "flex items-center gap-1.5 transition-colors motion-reduce:transition-none",
                isMet && "text-success",
            )}
        >
            <CheckIcon
                aria-hidden="true"
                strokeWidth={2.5}
                className={cn("size-4 shrink-0", !isMet && "opacity-45")}
            />
            At least 6 characters
        </FieldDescription>
    );
}
