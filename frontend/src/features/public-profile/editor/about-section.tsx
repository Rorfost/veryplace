import type { UseFormReturn } from "react-hook-form";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { Button } from "@/components/ui/button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Textarea } from "@/components/ui/textarea";
import { toast } from "@/components/ui/toast";
import { showServerError } from "@/lib/form-errors";
import { useChangeProfile } from "../mutations";
import { EditorSection } from "./editor-section";
import { type AboutValues, MAX_ABOUT } from "./schemas";

type AboutSectionProps = {
    form: UseFormReturn<AboutValues>;
    showsPhoto: boolean;
    hasPhoto: boolean;
};

/** A few words about the user, and the photo. */
export function AboutSection({
    form,
    showsPhoto,
    hasPhoto,
}: AboutSectionProps) {
    const save = useChangeProfile();
    const photo = useChangeProfile();
    const { errors, isDirty } = form.formState;

    const submit = form.handleSubmit(({ about }) =>
        save.mutate(
            // The backend removes the text for "null".
            { about: about || null },
            {
                onSuccess: (profile) => {
                    form.reset({ about: profile.about ?? "" });
                    toast.add({ type: "success", title: "Text saved" });
                },
                onError: (error) => showServerError(form, error),
            },
        ),
    );

    return (
        <EditorSection
            title="About you"
            help="Your name and your username are always on the page. Your email is not."
        >
            <div className="flex flex-col gap-7">
                <Form form={form} onSubmit={submit}>
                    <FormError>{errors.root?.server?.message}</FormError>

                    <Field invalid={errors.about !== undefined}>
                        <FieldLabel>Short text</FieldLabel>
                        <Textarea
                            dir="auto"
                            maxLength={MAX_ABOUT}
                            {...form.register("about")}
                        />
                        <FieldDescription>
                            Who you are or what you do, in up to {MAX_ABOUT}{" "}
                            characters. Leave it empty for no text.
                        </FieldDescription>
                        <FieldError>{errors.about?.message}</FieldError>
                    </Field>

                    <Button
                        type="submit"
                        variant={isDirty ? "default" : "outline"}
                        loading={save.isPending}
                        className="self-start"
                    >
                        Save text
                    </Button>
                </Form>

                {hasPhoto && (
                    <SwitchRow
                        title="Show my photo"
                        text="Without it, the page has the first letter of your name."
                        isOn={
                            photo.isPending
                                ? (photo.variables.showsPhoto ?? showsPhoto)
                                : showsPhoto
                        }
                        onChange={(showsPhoto) =>
                            photo.mutate(
                                { showsPhoto },
                                { onError: showProblem },
                            )
                        }
                    />
                )}
            </div>
        </EditorSection>
    );
}
