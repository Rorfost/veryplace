import { Controller, useFormContext, useWatch } from "react-hook-form";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { reportReasons } from "./reasons";
import type { ReportValues } from "./schemas";

type ReportFieldsProps = {
    asksForLink: boolean;
    isAboutThing: boolean;
    /** Such as "link" or "note". */
    name: string;
};

/** The questions of a report, inside a Form. */
export function ReportFields({
    asksForLink,
    isAboutThing,
    name,
}: ReportFieldsProps) {
    const { control, register, formState } = useFormContext<ReportValues>();
    const { errors } = formState;
    const isOther = useWatch({ control, name: "reason" }) === "OTHER";
    const needsDetails = isOther || isAboutThing;

    return (
        <>
            <FormError>{errors.root?.server?.message}</FormError>

            {asksForLink && (
                <Field invalid={errors.link !== undefined}>
                    <FieldLabel>Link</FieldLabel>
                    <Input
                        inputMode="url"
                        autoComplete="off"
                        autoCapitalize="none"
                        spellCheck={false}
                        {...register("link")}
                    />
                    <FieldError>{errors.link?.message}</FieldError>
                    <FieldDescription>
                        The link from VeryPlace that you opened, not the website
                        behind it.
                    </FieldDescription>
                </Field>
            )}

            <Field invalid={errors.reason !== undefined}>
                <FieldLabel>What is wrong?</FieldLabel>
                <Controller
                    control={control}
                    name="reason"
                    render={({ field }) => (
                        <ChoiceGroup
                            ref={field.ref}
                            options={reportReasons}
                            value={field.value ?? null}
                            onValueChange={field.onChange}
                            className="grid sm:grid-cols-2"
                        />
                    )}
                />
                <FieldError>{errors.reason?.message}</FieldError>
            </Field>

            <Field invalid={errors.details !== undefined}>
                <FieldLabel>
                    {needsDetails ? "Details" : "Details (optional)"}
                </FieldLabel>
                <Textarea dir="auto" {...register("details")} />
                <FieldError>{errors.details?.message}</FieldError>
                <FieldDescription>
                    {isAboutThing
                        ? "What did you see?"
                        : "What did you see, and where did you find the link?"}
                </FieldDescription>
            </Field>

            <Field invalid={errors.email !== undefined}>
                <FieldLabel>Your email (optional)</FieldLabel>
                <Input
                    type="email"
                    autoComplete="email"
                    {...register("email")}
                />
                <FieldError>{errors.email?.message}</FieldError>
                <FieldDescription>
                    We write to you when your report arrives, and when we have
                    decided.
                </FieldDescription>
            </Field>

            <p className="border-t pt-5 text-sm text-pretty text-muted-foreground">
                We save which {name} it is, your answers and the time, but not
                who you are. The person who shared it never learns who reported
                it. We delete your report after one year.
            </p>
        </>
    );
}
