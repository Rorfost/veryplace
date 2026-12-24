import type { UseFormReturn } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form } from "@/components/ui/form";
import { PasswordInput } from "@/components/ui/password-input";
import { FormError } from "../form-parts";
import type { ConfirmEmailValues } from "../schemas";

type ConfirmEmailFormProps = {
    form: UseFormReturn<ConfirmEmailValues>;
    isPending: boolean;
    onSubmit: (event: React.FormEvent) => void;
};

/** The password shows that the person who opens the link is the one who signed up. */
export function ConfirmEmailForm({
    form,
    isPending,
    onSubmit,
}: ConfirmEmailFormProps) {
    const { errors } = form.formState;

    return (
        <Form form={form} onSubmit={onSubmit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.password !== undefined}>
                <FieldLabel>Password</FieldLabel>
                <PasswordInput
                    autoComplete="current-password"
                    {...form.register("password")}
                />
                <FieldError>{errors.password?.message}</FieldError>
            </Field>

            <Button type="submit" loading={isPending}>
                Confirm email
            </Button>
        </Form>
    );
}
