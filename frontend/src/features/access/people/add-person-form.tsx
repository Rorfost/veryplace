import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm } from "react-hook-form";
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
import { toast } from "@/components/ui/toast";
import { showServerError } from "@/lib/form-errors";
import { type NewPerson, usePeople } from "../mutations";
import type { OwnThing } from "../queries";
import { RightMenu } from "./right-menu";

const schema = z.object({
    person: z.string().trim().min(1, "Enter a username or an email."),
    right: z.enum(["VIEW", "ADD", "EDIT"]),
});

type Values = z.infer<typeof schema>;

/** People write a username with or without the "@". An email has it in the middle. */
export function toNewPerson({ person, right }: Values): NewPerson {
    const name = person.replace(/^@/, "");

    return name.includes("@")
        ? { email: name, right }
        : { username: name, right };
}

const errorsOfPerson = {
    USERNAME_NOT_FOUND: "person",
    OWN_ACCESS: "person",
} as const;

/** One field for both, because nobody should have to think about which one it is. */
export function AddPersonForm({ thing }: { thing: OwnThing }) {
    const { add } = usePeople(thing);
    const form = useForm<Values>({
        resolver: zodResolver(schema),
        defaultValues: { person: "", right: "VIEW" },
    });
    const { errors, isSubmitting } = form.formState;

    const submit = form.handleSubmit(async (values) => {
        const person = toNewPerson(values);

        try {
            await add.mutateAsync(person);
        } catch (error) {
            const problem = error as Parameters<typeof showServerError>[1];

            // The field has another name than the one of the backend.
            if (problem.fieldErrors.length > 0) {
                form.setError("person", {
                    message: "Check the username or the email.",
                });
            } else {
                showServerError(form, problem, errorsOfPerson);
            }

            return;
        }

        form.reset({ person: "", right: values.right });
        form.setFocus("person");
        toast.add(
            "email" in person
                ? {
                      type: "success",
                      title: `${person.email} is invited`,
                      description: "It works after a login with this email.",
                  }
                : {
                      type: "success",
                      title: `@${person.username} can open this now`,
                  },
        );
    });

    return (
        <Form form={form} onSubmit={submit} className="gap-3">
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.person !== undefined}>
                <FieldLabel>Username or email</FieldLabel>
                <div className="flex flex-wrap gap-2">
                    <Input
                        type="text"
                        inputMode="email"
                        autoComplete="off"
                        autoCapitalize="none"
                        autoCorrect="off"
                        spellCheck={false}
                        maxLength={254}
                        className="min-w-0 flex-[1_1_14rem]"
                        {...form.register("person")}
                    />
                    <div className="flex gap-2">
                        <Controller
                            control={form.control}
                            name="right"
                            render={({ field }) => (
                                <RightMenu
                                    kind={thing.kind}
                                    right={field.value}
                                    label="New person"
                                    onChoose={field.onChange}
                                />
                            )}
                        />
                        <Button type="submit" loading={isSubmitting}>
                            Add
                        </Button>
                    </div>
                </div>
                <FieldError>{errors.person?.message}</FieldError>
                <FieldDescription>
                    An email address gets one invitation. It works for 30 days.
                </FieldDescription>
            </Field>
        </Form>
    );
}
