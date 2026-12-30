import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { useAccount } from "@/features/account/session/login-watcher";
import type { BoxKind } from "@/features/sharing/box/share";
import {
    HiddenShareOptions,
    ShareOptions,
} from "@/features/sharing/options/share-options";
import {
    noShareOptions,
    shareOptionErrors,
    shareOptionsShape,
    toChangedRules,
    toNewRules,
    toShareOptions,
} from "@/features/sharing/options/share-options-values";
import type { ApiError } from "@/lib/api-client";
import { showServerError } from "@/lib/form-errors";
import type { OwnThing } from "../queries";
import { type ThingLink, useLinkChanges } from "./queries";

const schema = z.object({
    ...shareOptionsShape,
    label: z.string().trim().max(60, "Use at most 60 characters."),
});

type LinkFormProps = {
    thing: OwnThing;
    kind: BoxKind;
    /** Missing for a new link. */
    link?: ThingLink;
    onSaved: (link: ThingLink) => void;
};

/** The label and the rules of one more link. */
export function LinkForm({ thing, kind, link, onSaved }: LinkFormProps) {
    const { username } = useAccount();
    const { add, change } = useLinkChanges(thing);
    const form = useForm<z.infer<typeof schema>>({
        resolver: zodResolver(schema),
        defaultValues: {
            ...(link ? toShareOptions(link.share) : noShareOptions),
            label: link?.label ?? "",
        },
    });
    const { errors, isSubmitting } = form.formState;

    const submit = form.handleSubmit(async ({ label, ...rules }) => {
        try {
            onSaved(
                link
                    ? await change.mutateAsync({
                          linkId: link.id,
                          changes: {
                              ...toChangedRules(rules, link.share),
                              label: label || null,
                          },
                      })
                    : await add.mutateAsync({
                          ...toNewRules(rules),
                          label: label || undefined,
                      }),
            );
        } catch (error) {
            showServerError(form, error as ApiError, shareOptionErrors);
        }
    });

    const options = { kind, username: username ?? undefined };

    return (
        <Form form={form} onSubmit={submit} className="gap-6">
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.label !== undefined}>
                <FieldLabel>Who is it for?</FieldLabel>
                <Input
                    autoComplete="off"
                    placeholder="Family"
                    {...form.register("label")}
                />
                <FieldError>{errors.label?.message}</FieldError>
                <FieldDescription>
                    Only you see this. It helps you to find the right link
                    later.
                </FieldDescription>
            </Field>

            {link ? (
                <>
                    <ShareOptions {...options} saved={link.share} />
                    <Button
                        type="submit"
                        loading={isSubmitting}
                        className="self-start"
                    >
                        Save
                    </Button>
                </>
            ) : (
                <HiddenShareOptions {...options}>
                    <Button type="submit" loading={isSubmitting}>
                        Create link
                    </Button>
                </HiddenShareOptions>
            )}
        </Form>
    );
}
