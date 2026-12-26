import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { useAccount } from "@/features/account/session/login-watcher";
import { showServerError } from "@/lib/form-errors";
import { ShareOptions } from "../options/share-options";
import { shareOptionErrors } from "../options/share-options-values";
import { useUpdateLink } from "./mutations";
import type { Link } from "./queries";
import {
    linkSchema,
    type LinkValues,
    targetUrlErrors,
    toLinkChanges,
    toLinkValues,
} from "./schemas";
import { TargetUrlField } from "./target-url-field";

export function EditLinkForm({ link }: { link: Link }) {
    const { username } = useAccount();
    const update = useUpdateLink(link.id);

    const form = useForm<LinkValues>({
        resolver: zodResolver(linkSchema),
        // Follows a change on another device, but never replaces what the user types.
        values: toLinkValues(link),
        resetOptions: { keepDirtyValues: true },
    });
    const { errors } = form.formState;

    const submit = form.handleSubmit((values) => {
        const sent = JSON.stringify(form.getValues());

        update.mutate(toLinkChanges(values, link), {
            onSuccess: (changed) => {
                const typedMore = JSON.stringify(form.getValues()) !== sent;

                form.reset(toLinkValues(changed), {
                    keepDirtyValues: typedMore,
                });
                toast.add({ type: "success", title: "Link saved" });
            },
            onError: (error) =>
                showServerError(form, error, {
                    ...targetUrlErrors,
                    ...shareOptionErrors,
                }),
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

            <ShareOptions
                kind="link"
                username={username ?? undefined}
                saved={link}
            />

            <Button
                type="submit"
                loading={update.isPending}
                className="self-start"
            >
                Save link
            </Button>
        </Form>
    );
}
