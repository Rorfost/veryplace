import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { useAccount } from "@/features/account/session/login-watcher";
import { showServerError } from "@/lib/form-errors";
import { ShareOptions } from "../options/share-options";
import { shareOptionErrors } from "../options/share-options-values";
import { rememberSent } from "../owner/remember-sent";
import { useUpdateText } from "./mutations";
import type { SharedText } from "./queries";
import {
    textSchema,
    type TextValues,
    toTextChanges,
    toTextValues,
} from "./schemas";
import { TextFields } from "./text-fields";

export function EditTextForm({ text }: { text: SharedText }) {
    const { username } = useAccount();
    const update = useUpdateText(text.id);

    const form = useForm<TextValues>({
        resolver: zodResolver(textSchema),
        // Follows a change on another device, but never replaces what the user types.
        values: toTextValues(text),
        resetOptions: { keepDirtyValues: true },
    });
    const { errors } = form.formState;

    const submit = form.handleSubmit((values) => {
        const showSaved = rememberSent(form);

        update.mutate(toTextChanges(values, text), {
            onSuccess: (changed) => {
                showSaved(toTextValues(changed));
                toast.add({ type: "success", title: "Text saved" });
            },
            onError: (error) => showServerError(form, error, shareOptionErrors),
        });
    });

    return (
        <Form form={form} onSubmit={submit} className="gap-6">
            <FormError>{errors.root?.server?.message}</FormError>

            <TextFields />

            <ShareOptions
                kind="text"
                username={username ?? undefined}
                saved={text}
            />

            <Button
                type="submit"
                loading={update.isPending}
                className="self-start"
            >
                Save text
            </Button>
        </Form>
    );
}
