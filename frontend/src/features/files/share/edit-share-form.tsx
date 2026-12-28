import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { useAccount } from "@/features/account/session/login-watcher";
import { ShareOptions } from "@/features/sharing/options/share-options";
import {
    shareOptionErrors,
    type ShareOptionsValues,
    toChangedRules,
    toShareOptions,
} from "@/features/sharing/options/share-options-values";
import { rememberSent } from "@/features/sharing/owner/remember-sent";
import { showServerError } from "@/lib/form-errors";
import type { FileShare } from "../queries";
import { useUpdateFileShare } from "./mutations";
import { shareSchema } from "./schemas";

type EditShareFormProps = { fileId: string; share: FileShare };

export function EditShareForm({ fileId, share }: EditShareFormProps) {
    const { username } = useAccount();
    const update = useUpdateFileShare(fileId);

    const form = useForm<ShareOptionsValues>({
        resolver: zodResolver(shareSchema),
        // Follows a change on another device, but never replaces what the user types.
        values: toShareOptions(share),
        resetOptions: { keepDirtyValues: true },
    });

    const submit = form.handleSubmit((values) => {
        const showSaved = rememberSent(form);

        update.mutate(toChangedRules(values, share), {
            onSuccess: (changed) => {
                showSaved(toShareOptions(changed));
                toast.add({ type: "success", title: "Options saved" });
            },
            onError: (error) => showServerError(form, error, shareOptionErrors),
        });
    });

    return (
        <Form form={form} onSubmit={submit} className="gap-6">
            <FormError>{form.formState.errors.root?.server?.message}</FormError>

            <ShareOptions
                kind="file"
                username={username ?? undefined}
                saved={share}
            />

            <Button
                type="submit"
                loading={update.isPending}
                className="self-start"
            >
                Save options
            </Button>
        </Form>
    );
}
