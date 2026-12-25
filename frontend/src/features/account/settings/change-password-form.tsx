import Link from "next/link";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form } from "@/components/ui/form";
import { PasswordInput } from "@/components/ui/password-input";
import { showServerError } from "@/lib/form-errors";
import { FormError, textLink } from "../form-parts";
import { useChangePassword } from "../mutations";
import { NewPasswordField } from "../new-password-field";
import { changePasswordSchema, type ChangePasswordValues } from "../schemas";
import { useAccount } from "../session/login-watcher";

type ChangePasswordFormProps = {
    onChanged: () => void;
    onCancel: () => void;
};

export function ChangePasswordForm({
    onChanged,
    onCancel,
}: ChangePasswordFormProps) {
    const { email } = useAccount();
    const change = useChangePassword();

    const form = useForm<ChangePasswordValues>({
        resolver: zodResolver(changePasswordSchema),
        defaultValues: { currentPassword: "", newPassword: "" },
    });

    const { errors } = form.formState;
    const newPassword = useWatch({
        control: form.control,
        name: "newPassword",
    });

    const submit = form.handleSubmit((values) =>
        change.mutate(values, {
            onSuccess: onChanged,
            onError: (error) =>
                showServerError(form, error, {
                    WRONG_CURRENT_PASSWORD: "currentPassword",
                    SAME_PASSWORD: "newPassword",
                    LEAKED_PASSWORD: "newPassword",
                }),
        }),
    );

    return (
        <Form form={form} onSubmit={submit} className="max-w-md">
            <FormError>{errors.root?.server?.message}</FormError>

            {/* Tells password managers which account gets the new password. */}
            <input
                type="text"
                name="username"
                autoComplete="username"
                value={email}
                readOnly
                hidden
            />

            <Field invalid={errors.currentPassword !== undefined}>
                <div className="flex items-baseline justify-between gap-4">
                    <FieldLabel>Current password</FieldLabel>
                    <Link href="/forgot-password" className={textLink}>
                        Forgot password?
                    </Link>
                </div>
                <PasswordInput
                    autoComplete="current-password"
                    autoFocus
                    {...form.register("currentPassword")}
                />
                <FieldError>{errors.currentPassword?.message}</FieldError>
            </Field>

            <NewPasswordField
                label="New password"
                password={newPassword}
                error={errors.newPassword}
                {...form.register("newPassword")}
            />

            <div className="flex flex-wrap gap-3">
                <Button type="submit" loading={change.isPending}>
                    Change password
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
