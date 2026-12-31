import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { showServerError } from "@/lib/form-errors";
import { rememberSent } from "../owner/remember-sent";
import { useUpdateText } from "./mutations";
import type { SharedText } from "./queries";
import {
    textFieldsSchema,
    type TextFieldsValues,
    toTextChanges,
    toTextValues,
} from "./schemas";
import { TextFields } from "./text-fields";

/** Changes the words, the title and the look of a text. */
export function EditTextForm({ text }: { text: SharedText }) {
    const update = useUpdateText(text.id);

    const form = useForm<TextFieldsValues>({
        resolver: zodResolver(textFieldsSchema),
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
            onError: (error) => showServerError(form, error),
        });
    });

    return (
        <Form form={form} onSubmit={submit} className="gap-6">
            <FormError>{errors.root?.server?.message}</FormError>

            <TextFields />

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
