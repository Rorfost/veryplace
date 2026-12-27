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
import type { ReportValues } from "./schemas";

const reasons = [
    {
        value: "SPAM",
        label: "Spam",
        description: "Advertising that nobody asked for.",
    },
    {
        value: "PHISHING",
        label: "Phishing",
        description: "It tries to steal passwords, money or data.",
    },
    {
        value: "HARMFUL",
        label: "Harmful",
        description: "A virus, violence, hate or something illegal.",
    },
    {
        value: "OTHER",
        label: "Something else",
        description: "Such as a private photo or a copy of your work.",
    },
] as const;

/** The questions of a report, inside a Form. */
export function ReportFields({ asksForLink }: { asksForLink: boolean }) {
    const { control, register, formState } = useFormContext<ReportValues>();
    const { errors } = formState;
    const needsDetails = useWatch({ control, name: "reason" }) === "OTHER";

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
                            options={reasons}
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
                    What did you see, and where did you find the link?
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
                    Only if we may write to you about this report.
                </FieldDescription>
            </Field>

            <p className="border-t pt-5 text-sm text-pretty text-muted-foreground">
                We save the link, your answers and the time, but not who you
                are. The person who shared it does not learn about your report.
                We delete it after one year.
            </p>
        </>
    );
}
