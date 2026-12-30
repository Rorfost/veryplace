import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { useAccount } from "@/features/account/session/login-watcher";
import type { ApiError } from "@/lib/api-client";
import { showServerError } from "@/lib/form-errors";
import { ShareOptions } from "../options/share-options";
import {
    shareOptionErrors,
    shareOptionsSchema,
    type ShareOptionsValues,
    toChangedRules,
    toShareOptions,
} from "../options/share-options-values";
import { rememberSent } from "../owner/remember-sent";
import type { BoxKind, ShareInBox, ShareActions } from "./share";

type ShareRulesFormProps = {
    kind: BoxKind;
    share: ShareInBox;
    change: ShareActions["change"];
};

/** Changes the name, the end, the password and the limit of a link. */
export function ShareRulesForm({ kind, share, change }: ShareRulesFormProps) {
    const { username } = useAccount();

    const form = useForm<ShareOptionsValues>({
        resolver: zodResolver(shareOptionsSchema),
        // Follows a change on another device, but never replaces what the user types.
        values: toShareOptions(share),
        resetOptions: { keepDirtyValues: true },
    });
    const { errors, isSubmitting } = form.formState;

    const submit = form.handleSubmit(async (values) => {
        const showSaved = rememberSent(form);

        try {
            const changed = await change(toChangedRules(values, share));

            showSaved(toShareOptions(changed));
            toast.add({ type: "success", title: "Options saved" });
        } catch (error) {
            showServerError(form, error as ApiError, shareOptionErrors);
        }
    });

    return (
        <Form form={form} onSubmit={submit} className="gap-6">
            <FormError>{errors.root?.server?.message}</FormError>

            <ShareOptions
                kind={kind}
                username={username ?? undefined}
                saved={share}
            />

            <Button type="submit" loading={isSubmitting} className="self-start">
                Save options
            </Button>
        </Form>
    );
}
