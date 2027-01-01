import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { showServerError } from "@/lib/form-errors";
import { ShareOptions } from "../options/share-options";
import { shareOptionErrors } from "../options/share-options-values";
import { useCreateSecret } from "./mutations";
import { emptySecret, secretSchema, type SecretValues } from "./schemas";

type CreateSecretFormProps = {
    /** The start of the form. */
    secret?: string;
    autoFocus?: boolean;
    /** Gets the complete link. Nobody can make it again later. */
    onCreated: (link: string) => void;
};

/** It also works for somebody without an account. */
export function CreateSecretForm({
    secret = "",
    autoFocus,
    onCreated,
}: CreateSecretFormProps) {
    const create = useCreateSecret();

    const form = useForm<SecretValues>({
        resolver: zodResolver(secretSchema),
        defaultValues: { ...emptySecret, secret },
    });
    const { errors } = form.formState;

    const submit = form.handleSubmit((values) =>
        create.mutate(values, {
            onSuccess: onCreated,
            onError: (error) => showServerError(form, error, shareOptionErrors),
        }),
    );

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.secret !== undefined}>
                <FieldLabel>Your secret</FieldLabel>
                <Textarea
                    dir="auto"
                    autoComplete="off"
                    autoCapitalize="none"
                    autoCorrect="off"
                    spellCheck={false}
                    autoFocus={autoFocus}
                    {...form.register("secret")}
                />
                <FieldError>{errors.secret?.message}</FieldError>
                <FieldDescription>
                    Such as a password or a code. Your browser locks it before
                    it leaves this device, so we cannot read it.
                </FieldDescription>
            </Field>

            <Field invalid={errors.label !== undefined}>
                <FieldLabel>Label</FieldLabel>
                <Input
                    autoComplete="off"
                    placeholder="Wi-Fi for guests"
                    {...form.register("label")}
                />
                <FieldError>{errors.label?.message}</FieldError>
                <FieldDescription>
                    Helps you to find it in your list. The label is not locked,
                    so do not write the secret here.
                </FieldDescription>
            </Field>

            <ShareOptions kind="secret" />

            <Button
                type="submit"
                loading={create.isPending}
                className="self-end"
            >
                Create secret link
            </Button>
        </Form>
    );
}
