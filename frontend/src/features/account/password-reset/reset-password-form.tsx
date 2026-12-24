import { useWatch, type UseFormReturn } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form } from "@/components/ui/form";
import { FormError } from "../form-parts";
import { NewPasswordField } from "../new-password-field";
import type { ResetPasswordValues } from "../schemas";

type ResetPasswordFormProps = {
    form: UseFormReturn<ResetPasswordValues>;
    isPending: boolean;
    onSubmit: (event: React.FormEvent) => void;
    onPasswordVisibilityChange: (isVisible: boolean) => void;
};

export function ResetPasswordForm({
    form,
    isPending,
    onSubmit,
    onPasswordVisibilityChange,
}: ResetPasswordFormProps) {
    const { errors } = form.formState;

    const password = useWatch({ control: form.control, name: "newPassword" });

    return (
        <Form form={form} onSubmit={onSubmit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <NewPasswordField
                label="New password"
                password={password}
                error={errors.newPassword}
                onVisibilityChange={onPasswordVisibilityChange}
                {...form.register("newPassword")}
            />

            <Button type="submit" loading={isPending}>
                Save password
            </Button>
        </Form>
    );
}
