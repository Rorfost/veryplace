import { Controller, useFormContext, useWatch } from "react-hook-form";
import { cn } from "cn";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import type { TextValues } from "./schemas";

const formats = [
    { value: "PLAIN", label: "Text" },
    { value: "CODE", label: "Code" },
] as const;

/** The text and how it looks. Use it inside a Form with "textSchema". */
export function TextFields({ autoFocus }: { autoFocus?: boolean }) {
    const { control, register, formState } = useFormContext<TextValues>();
    const { errors } = formState;
    const isCode =
        useWatch<TextValues, "format">({ name: "format" }) === "CODE";

    return (
        <>
            <Field invalid={errors.content !== undefined}>
                <FieldLabel>Your text</FieldLabel>
                <Textarea
                    // With "auto", a text in Arabic or Hebrew starts on the right.
                    dir={isCode ? "ltr" : "auto"}
                    // Long lines of code stay whole, as on the page that people open.
                    wrap={isCode ? "off" : "soft"}
                    spellCheck={!isCode}
                    autoFocus={autoFocus}
                    className={cn(
                        "min-h-56",
                        isCode && "font-mono text-sm leading-relaxed",
                    )}
                    {...register("content")}
                />
                <FieldError>{errors.content?.message}</FieldError>
            </Field>

            <Field>
                <FieldLabel>Show it as</FieldLabel>
                <Controller
                    control={control}
                    name="format"
                    render={({ field }) => (
                        <ChoiceGroup
                            options={formats}
                            value={field.value}
                            onValueChange={field.onChange}
                        />
                    )}
                />
                <FieldDescription>
                    Code keeps every line whole and lines up all letters.
                </FieldDescription>
            </Field>

            <Field invalid={errors.title !== undefined}>
                <FieldLabel>Title</FieldLabel>
                <Input autoComplete="off" {...register("title")} />
                <FieldError>{errors.title?.message}</FieldError>
                <FieldDescription>
                    People see it above the text. You can leave it empty.
                </FieldDescription>
            </Field>
        </>
    );
}
