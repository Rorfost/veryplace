import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Form, FormError } from "@/components/ui/form";
import { useAccount } from "@/features/account/session/login-watcher";
import type { ApiError } from "@/lib/api-client";
import { showServerError } from "@/lib/form-errors";
import { HiddenShareOptions } from "../options/share-options";
import {
    noShareOptions,
    shareOptionErrors,
    shareOptionsSchema,
    type ShareOptionsValues,
    toNewRules,
} from "../options/share-options-values";
import { type BoxKind, describeSharing, type ShareActions } from "./share";

type NewShareFormProps = {
    kind: BoxKind;
    create: NonNullable<ShareActions["create"]>;
    takesFocus: boolean;
};

/** Makes the link to something private. It says before the click what others will see. */
export function NewShareForm({ kind, create, takesFocus }: NewShareFormProps) {
    const { username } = useAccount();

    const form = useForm<ShareOptionsValues>({
        resolver: zodResolver(shareOptionsSchema),
        defaultValues: noShareOptions,
    });
    const { errors, isSubmitting } = form.formState;

    const submit = form.handleSubmit(async (values) => {
        try {
            await create(toNewRules(values));
        } catch (error) {
            showServerError(form, error as ApiError, shareOptionErrors);
        }
    });

    return (
        <Form form={form} onSubmit={submit}>
            <p className="text-pretty">{describeSharing(kind)}</p>

            <FormError>{errors.root?.server?.message}</FormError>

            <HiddenShareOptions kind={kind} username={username ?? undefined}>
                <Button
                    type="submit"
                    size="lg"
                    loading={isSubmitting}
                    autoFocus={takesFocus}
                >
                    Create link
                </Button>
            </HiddenShareOptions>
        </Form>
    );
}
