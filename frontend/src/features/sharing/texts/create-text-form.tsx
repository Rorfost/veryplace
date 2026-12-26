import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { showServerError } from "@/lib/form-errors";
import { HiddenShareOptions } from "../options/share-options";
import { shareOptionErrors } from "../options/share-options-values";
import { useCreateText } from "./mutations";
import type { SharedText } from "./queries";
import { emptyText, textSchema, type TextValues } from "./schemas";
import { TextFields } from "./text-fields";

type CreateTextFormProps = {
    /** For the address with a name. Without it, the form works for somebody without an account. */
    username?: string;
    autoFocus?: boolean;
    onCreated: (text: SharedText) => void;
};

export function CreateTextForm({
    username,
    autoFocus,
    onCreated,
}: CreateTextFormProps) {
    const create = useCreateText();

    const form = useForm<TextValues>({
        resolver: zodResolver(textSchema),
        defaultValues: emptyText,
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

            <TextFields autoFocus={autoFocus} />

            <HiddenShareOptions kind="text" username={username}>
                <Button type="submit" loading={create.isPending}>
                    Share text
                </Button>
            </HiddenShareOptions>
        </Form>
    );
}
