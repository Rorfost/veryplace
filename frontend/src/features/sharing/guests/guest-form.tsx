import { useEffect, useRef } from "react";
import { Field as FieldPrimitive } from "@base-ui/react/field";
import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm, useFormContext, useWatch } from "react-hook-form";
import { cn } from "cn";
import { GoogleAdvisory } from "@/components/google-advisory";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { AgreementNote } from "@/features/legal/agreement-note";
import { showServerError } from "@/lib/form-errors";
import { NameInput } from "../options/name-input";
import type { GuestItem } from "./guest-items";
import { useShareAsGuest } from "./mutations";
import {
    type GuestKind,
    guestKinds,
    guestShareErrors,
    guestShareSchema,
    type GuestShareValues,
    nothingToShare,
    toKind,
} from "./schemas";

type GuestFormProps = {
    label: string;
    autoFocus?: boolean;
    /** What the visitor is about to share, and null when the field is empty. */
    onKindChange?: (kind: GuestKind | null) => void;
    onShared: (item: GuestItem) => void;
};

/**
 * One field for everything that works without an account. It finds out by itself if this is a link or
 * a text. The rest shows up only when there is something to share.
 */
export function GuestForm({
    label,
    autoFocus,
    onKindChange,
    onShared,
}: GuestFormProps) {
    const share = useShareAsGuest();

    const form = useForm<GuestShareValues>({
        resolver: zodResolver(guestShareSchema),
        defaultValues: nothingToShare,
    });
    const { errors } = form.formState;

    const values = useWatch({ control: form.control });
    const { content = "", chosenKind = null } = values;
    const isEmpty = content.trim() === "";
    const kind = toKind({ content, chosenKind });
    const shownKind = isEmpty ? null : kind;

    useEffect(() => onKindChange?.(shownKind), [onKindChange, shownKind]);

    // "share.isPending" is true only after the page is drawn again, and that is too late for a second
    // Enter in the same moment.
    const isSending = useRef(false);

    function send(ready: GuestShareValues) {
        if (isSending.current) {
            return;
        }

        isSending.current = true;

        share.mutate(ready, {
            onSuccess: onShared,
            onError: (error) => showServerError(form, error, guestShareErrors),
            onSettled: () => {
                isSending.current = false;
            },
        });
    }

    function submit(event?: React.SyntheticEvent) {
        return form.handleSubmit(send)(event);
    }

    function sendWithEnter(event: React.KeyboardEvent) {
        const isEnter = event.key === "Enter" && !event.nativeEvent.isComposing;
        const wantsNewLine =
            event.shiftKey ||
            (kind !== "LINK" && !event.ctrlKey && !event.metaKey);

        if (isEnter && !wantsNewLine) {
            event.preventDefault();
            void submit();
        }
    }

    return (
        <Form form={form} onSubmit={submit} className="gap-3">
            <Field invalid={errors.content !== undefined}>
                <FieldLabel>{label}</FieldLabel>

                <div
                    className={cn(
                        "rounded-xl border bg-card transition-[border-color,box-shadow] duration-150 has-[textarea:focus-visible]:ring-1 motion-reduce:transition-none",
                        errors.content
                            ? "border-error ring-error"
                            : "border-input ring-ring focus-within:border-ring hover:not-focus-within:border-input-hover",
                    )}
                >
                    <div className="flex items-start gap-2 p-1.5">
                        <FieldPrimitive.Control
                            render={
                                <textarea
                                    // For browsers that do not know "field-sizing".
                                    rows={Math.min(
                                        content.split("\n").length,
                                        8,
                                    )}
                                    dir={kind === "LINK" ? "ltr" : "auto"}
                                    wrap={kind === "CODE" ? "off" : "soft"}
                                    spellCheck={kind === "PLAIN"}
                                    placeholder="Paste a link or write a text"
                                    autoFocus={autoFocus}
                                    onKeyDown={sendWithEnter}
                                    className={cn(
                                        "field-sizing-content max-h-72 min-h-control min-w-0 flex-1 resize-none bg-transparent px-3 py-2.5 text-base wrap-anywhere outline-none placeholder:text-muted-foreground",
                                        kind === "CODE" && "font-mono text-sm",
                                    )}
                                    {...form.register("content", {
                                        onChange: ({ target }) => {
                                            // The next thing may be of another kind.
                                            if (target.value.trim() === "") {
                                                form.setValue(
                                                    "chosenKind",
                                                    null,
                                                );
                                            }
                                        },
                                    })}
                                />
                            }
                        />

                        <Button
                            type="submit"
                            // "Get started" is the main button as long as this one has nothing to do.
                            variant={isEmpty ? "secondary" : "default"}
                            loading={share.isPending}
                        >
                            Share
                        </Button>
                    </div>

                    {!isEmpty && <GuestOptions kind={kind} />}
                </div>

                <FieldError>{errors.content?.message}</FieldError>
                {errors.content?.type === "LINK_TARGET_DANGEROUS" && (
                    <GoogleAdvisory />
                )}

                {!isEmpty && (
                    <FieldDescription>
                        Anyone with the link can open it for 30 days.
                    </FieldDescription>
                )}
            </Field>

            {/* It only matters for somebody who is about to share. */}
            {!isEmpty && <AgreementNote action="When you share" />}

            {errors.root?.server && (
                <FormError>
                    <p>{errors.root.server.message}</p>
                    {needsAccount(errors.root.server.type) && (
                        <ButtonLink
                            href="/signup"
                            variant="outline"
                            className="mt-2 self-start"
                        >
                            Create a free account
                        </ButtonLink>
                    )}
                </FormError>
            )}
        </Form>
    );
}

function needsAccount(code: string | number | undefined) {
    return code === "GUEST_LIMIT" || code === "GUEST_SHARING_OFF";
}

function GuestOptions({ kind }: { kind: GuestKind }) {
    const { control, formState, clearErrors } =
        useFormContext<GuestShareValues>();
    const nameError = formState.errors.name;

    return (
        // Opens slowly, because everything below it on the page moves down.
        <div className="grid grid-rows-[1fr] transition-[grid-template-rows,opacity] duration-300 ease-settle motion-reduce:transition-none starting:grid-rows-[0fr] starting:opacity-0">
            <div className="min-h-0 overflow-hidden">
                <div className="flex flex-wrap gap-x-8 gap-y-4 border-t px-4.5 pt-4 pb-4.5">
                    <Field className="w-auto">
                        <FieldLabel>Share it as</FieldLabel>
                        <Controller
                            control={control}
                            name="chosenKind"
                            render={({ field }) => (
                                <ChoiceGroup
                                    options={guestKinds}
                                    value={kind}
                                    onValueChange={(chosen) => {
                                        field.onChange(chosen);
                                        // It was about the other kind.
                                        clearErrors("content");
                                    }}
                                />
                            )}
                        />
                    </Field>

                    <Field
                        invalid={nameError !== undefined}
                        className="w-auto min-w-56 flex-1"
                    >
                        <FieldLabel>Own name, if you like</FieldLabel>
                        <div className="relative">
                            <span
                                aria-hidden="true"
                                className="absolute inset-y-0 left-3 flex items-center text-muted-foreground"
                            >
                                /s/
                            </span>
                            <NameInput
                                placeholder="my-guide"
                                className="pl-8.5"
                            />
                        </div>
                        <FieldError>{nameError?.message}</FieldError>
                    </Field>
                </div>
            </div>
        </div>
    );
}
