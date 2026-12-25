import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { showServerError } from "@/lib/form-errors";
import { FormError } from "../form-parts";
import type { useChangeEmail } from "../mutations";
import { changeEmailSchema, type ChangeEmailValues } from "../schemas";
import { useAccount } from "../session/login-watcher";
import {
    AccountForPasswordManager,
    CurrentPasswordField,
} from "./current-password-field";

type ChangeEmailFormProps = {
    /** From the part around this form, which stays when the form is gone. */
    change: ReturnType<typeof useChangeEmail>;
    onSent: () => void;
    onCancel: () => void;
};

export function ChangeEmailForm({
    change,
    onSent,
    onCancel,
}: ChangeEmailFormProps) {
    const { email } = useAccount();

    const form = useForm<ChangeEmailValues>({
        resolver: zodResolver(changeEmailSchema),
        defaultValues: { newEmail: "", currentPassword: "" },
    });

    const { errors } = form.formState;

    const submit = form.handleSubmit((values) =>
        change.mutate(values, {
            onSuccess: onSent,
            onError: (error) =>
                showServerError(form, error, {
                    SAME_EMAIL: "newEmail",
                    WRONG_CURRENT_PASSWORD: "currentPassword",
                }),
        }),
    );

    return (
        <Form form={form} onSubmit={submit} className="max-w-md">
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.newEmail !== undefined}>
                <FieldLabel>New email</FieldLabel>
                <Input
                    type="email"
                    autoComplete="email"
                    autoFocus
                    {...form.register("newEmail")}
                />
                <FieldError>{errors.newEmail?.message}</FieldError>
            </Field>

            <AccountForPasswordManager email={email} />

            <CurrentPasswordField
                error={errors.currentPassword}
                {...form.register("currentPassword")}
            />

            <div className="flex flex-wrap gap-3">
                <Button type="submit" loading={change.isPending}>
                    Send link
                </Button>
                <Button
                    variant="outline"
                    disabled={change.isPending}
                    onClick={onCancel}
                >
                    Cancel
                </Button>
            </div>
        </Form>
    );
}
