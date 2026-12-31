import {
    ArrowDownIcon,
    ArrowUpIcon,
    LinkIcon,
    PlusIcon,
    XIcon,
} from "lucide-react";
import { useFieldArray, type UseFormReturn } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toast";
import { showServerError } from "@/lib/form-errors";
import { useSaveProfileLinks } from "../mutations";
import { EditorSection } from "./editor-section";
import {
    type LinksValues,
    MAX_ADDRESS,
    MAX_LABEL,
    MAX_LINKS,
    toFormLinks,
} from "./schemas";

/** Other pages of the user, such as GitHub, and also an email address. */
export function LinksSection({ form }: { form: UseFormReturn<LinksValues> }) {
    const { fields, append, remove, move } = useFieldArray({
        control: form.control,
        name: "links",
    });
    const save = useSaveProfileLinks();
    const { errors, isDirty } = form.formState;

    const submit = form.handleSubmit(({ links }) =>
        save.mutate(links, {
            onSuccess: (profile) => {
                form.reset({ links: toFormLinks(profile.links) });
                toast.add({ type: "success", title: "Links saved" });
            },
            onError: (error) => showServerError(form, error),
        }),
    );

    return (
        <EditorSection
            title="Links"
            help="GitHub, LinkedIn, Codeforces, your own website, or an email address for new contacts. We find the name and the icon."
        >
            <Form form={form} onSubmit={submit}>
                <FormError>{errors.root?.server?.message}</FormError>

                {fields.length > 0 && (
                    <ul className="flex flex-col gap-5">
                        {fields.map((field, index) => {
                            const problems = errors.links?.[index];

                            return (
                                <li
                                    key={field.id}
                                    className="grid gap-3 border-b pb-5 sm:grid-cols-[minmax(0,1fr)_11rem]"
                                >
                                    <Field
                                        invalid={problems?.url !== undefined}
                                    >
                                        <FieldLabel>Address</FieldLabel>
                                        <Input
                                            inputMode="url"
                                            autoCapitalize="none"
                                            autoComplete="off"
                                            spellCheck={false}
                                            maxLength={MAX_ADDRESS}
                                            placeholder="github.com/you"
                                            {...form.register(
                                                `links.${index}.url`,
                                            )}
                                        />
                                        <FieldError>
                                            {problems?.url?.message}
                                        </FieldError>
                                    </Field>

                                    <Field>
                                        <FieldLabel>Name (optional)</FieldLabel>
                                        <Input
                                            dir="auto"
                                            maxLength={MAX_LABEL}
                                            {...form.register(
                                                `links.${index}.label`,
                                            )}
                                        />
                                    </Field>

                                    <div className="-ml-2.5 flex sm:col-span-2">
                                        <Button
                                            variant="ghost"
                                            size="icon"
                                            aria-label={`Move link ${index + 1} up`}
                                            disabled={index === 0}
                                            onClick={() =>
                                                move(index, index - 1)
                                            }
                                        >
                                            <ArrowUpIcon aria-hidden="true" />
                                        </Button>
                                        <Button
                                            variant="ghost"
                                            size="icon"
                                            aria-label={`Move link ${index + 1} down`}
                                            disabled={
                                                index === fields.length - 1
                                            }
                                            onClick={() =>
                                                move(index, index + 1)
                                            }
                                        >
                                            <ArrowDownIcon aria-hidden="true" />
                                        </Button>
                                        <Button
                                            variant="ghost"
                                            aria-label={`Remove link ${index + 1}`}
                                            onClick={() => remove(index)}
                                        >
                                            <XIcon aria-hidden="true" />
                                            Remove
                                        </Button>
                                    </div>
                                </li>
                            );
                        })}
                    </ul>
                )}

                <div className="flex flex-wrap gap-3">
                    {(fields.length > 0 || isDirty) && (
                        <Button
                            type="submit"
                            variant={isDirty ? "default" : "outline"}
                            loading={save.isPending}
                        >
                            Save links
                        </Button>
                    )}
                    {fields.length < MAX_LINKS && (
                        <Button
                            variant="outline"
                            onClick={() => append({ url: "", label: "" })}
                        >
                            {fields.length === 0 ? (
                                <LinkIcon aria-hidden="true" />
                            ) : (
                                <PlusIcon aria-hidden="true" />
                            )}
                            {fields.length === 0
                                ? "Add a link"
                                : "Add another link"}
                        </Button>
                    )}
                </div>
            </Form>
        </EditorSection>
    );
}
