import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { showServerError } from "@/lib/form-errors";
import { HiddenShareOptions } from "../options/share-options";
import {
    noShareOptions,
    shareOptionErrors,
} from "../options/share-options-values";
import { useCreateLink } from "./mutations";
import type { Link } from "./queries";
import { linkSchema, type LinkValues, targetUrlErrors } from "./schemas";
import { TargetUrlField } from "./target-url-field";

type CreateLinkFormProps = {
    /** For the address with a name. Without it, the form works for somebody without an account. */
    username?: string;
    autoFocus?: boolean;
    onCreated: (link: Link) => void;
};

export function CreateLinkForm({
    username,
    autoFocus,
    onCreated,
}: CreateLinkFormProps) {
    const create = useCreateLink();

    const form = useForm<LinkValues>({
        resolver: zodResolver(linkSchema),
        defaultValues: { targetUrl: "", ...noShareOptions },
    });
    const { errors } = form.formState;

    const submit = form.handleSubmit((values) =>
        create.mutate(values, {
            onSuccess: onCreated,
            onError: (error) =>
                showServerError(form, error, {
                    ...targetUrlErrors,
                    ...shareOptionErrors,
                }),
        }),
    );

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <TargetUrlField
                autoFocus={autoFocus}
                error={errors.targetUrl}
                {...form.register("targetUrl")}
            />

            <HiddenShareOptions kind="link" username={username}>
                <Button type="submit" loading={create.isPending}>
                    Create short link
                </Button>
            </HiddenShareOptions>
        </Form>
    );
}
