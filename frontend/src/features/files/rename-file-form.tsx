import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toast";
import { rememberSent } from "@/features/sharing/owner/remember-sent";
import { showServerError } from "@/lib/form-errors";
import { useRenameFile } from "./mutations";
import { endingOf } from "./name-ending";
import type { SavedFile } from "./queries";
import { renameFileSchema, type RenameFileValues } from "./schemas";

export function RenameFileForm({ file }: { file: SavedFile }) {
    const rename = useRenameFile(file.id);

    const form = useForm<RenameFileValues>({
        resolver: zodResolver(renameFileSchema),
        // Follows a change on another device, but never replaces what the user types.
        values: { name: file.name },
        resetOptions: { keepDirtyValues: true },
    });
    const { errors } = form.formState;

    const typed = useWatch({ control: form.control, name: "name" });
    const ending = endingOf(file.name);
    const losesEnding =
        ending !== undefined && endingOf(typed.trim()) !== ending;

    const submit = form.handleSubmit(({ name }) => {
        const showSaved = rememberSent(form);

        rename.mutate(name, {
            onSuccess: (changed) => {
                showSaved({ name: changed.name });
                toast.add({ type: "success", title: "Name saved" });
            },
            onError: (error) =>
                showServerError(form, error, { PROGRAM_NOT_SHAREABLE: "name" }),
        });
    });

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.name !== undefined}>
                <FieldLabel>File name</FieldLabel>
                <div className="flex gap-2">
                    <Input autoComplete="off" {...form.register("name")} />
                    <Button type="submit" loading={rename.isPending}>
                        Save name
                    </Button>
                </div>
                <FieldError>{errors.name?.message}</FieldError>

                {losesEnding && (
                    <FieldDescription>
                        Without{" "}
                        <span className="font-medium text-foreground">
                            {ending}
                        </span>{" "}
                        at the end, your device may not know how to open this
                        file.
                    </FieldDescription>
                )}
            </Field>
        </Form>
    );
}
