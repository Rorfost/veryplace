import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { showServerError } from "@/lib/form-errors";
import { rememberSent } from "../owner/remember-sent";
import { useUpdateLink } from "./mutations";
import type { Link } from "./queries";
import { targetSchema, targetUrlErrors, type TargetValues } from "./schemas";
import { TargetUrlField } from "./target-url-field";

/** Changes where a link goes. */
export function EditLinkForm({ link }: { link: Link }) {
    const update = useUpdateLink(link.id);

    const form = useForm<TargetValues>({
        resolver: zodResolver(targetSchema),
        // Follows a change on another device, but never replaces what the user types.
        values: { targetUrl: link.targetUrl },
        resetOptions: { keepDirtyValues: true },
    });
    const { errors } = form.formState;

    const submit = form.handleSubmit((values) => {
        const showSaved = rememberSent(form);

        update.mutate(values, {
            onSuccess: ({ targetUrl }) => {
                showSaved({ targetUrl });
                toast.add({ type: "success", title: "Address saved" });
            },
            onError: (error) => showServerError(form, error, targetUrlErrors),
        });
    });

    return (
        <Form form={form} onSubmit={submit} className="max-w-xl gap-6">
            <FormError>{errors.root?.server?.message}</FormError>

            <TargetUrlField
                error={errors.targetUrl}
                {...form.register("targetUrl")}
            >
                The short link stays the same, and opens the new page at once.
            </TargetUrlField>

            <Button
                type="submit"
                loading={update.isPending}
                className="self-start"
            >
                Save address
            </Button>
        </Form>
    );
}
