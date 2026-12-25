"use client";

import Link from "next/link";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { PageHeading } from "@/components/page-heading";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toast";
import { UserTile } from "@/components/user-tile";
import { showServerError } from "@/lib/form-errors";
import { FormError, textLink } from "../form-parts";
import { useUpdateAccount } from "../mutations";
import { profileSchema, type ProfileValues } from "../schemas";
import { useAccount } from "../session/login-watcher";
import { UsernameSection } from "../username/username-section";

/** Who the user is in VeryPlace. */
export function ProfileScreen() {
    const account = useAccount();
    const update = useUpdateAccount();

    const form = useForm<ProfileValues>({
        resolver: zodResolver(profileSchema),
        // Follows a change on another device, but never replaces what the user types.
        values: { name: account.name },
        resetOptions: { keepDirtyValues: true },
    });

    const { errors } = form.formState;
    const name = useWatch({ control: form.control, name: "name" });

    const submit = form.handleSubmit((checkedValues) => {
        const typedName = form.getValues("name");

        update.mutate(checkedValues, {
            onSuccess: (changed) => {
                toast.add({ type: "success", title: "Name saved" });

                const typedMore = form.getValues("name") !== typedName;
                form.reset(
                    { name: changed.name },
                    { keepDirtyValues: typedMore },
                );
            },
            onError: (error) => showServerError(form, error),
        });
    });

    return (
        <>
            <PageHeading>Profile</PageHeading>

            <div className="mt-8 mb-10 flex max-w-md flex-col gap-10 md:mt-10">
                <Form form={form} onSubmit={submit}>
                    <FormError>{errors.root?.server?.message}</FormError>

                    <Field invalid={errors.name !== undefined}>
                        <FieldLabel>Name</FieldLabel>
                        <Input autoComplete="name" {...form.register("name")} />
                        <FieldError>{errors.name?.message}</FieldError>
                    </Field>

                    <Button
                        type="submit"
                        loading={update.isPending}
                        className="self-start"
                    >
                        Save name
                    </Button>
                </Form>

                <UsernameSection />

                <dl>
                    <dt className="font-medium">Email</dt>
                    <dd className="mt-1 text-lg wrap-anywhere">
                        {account.email}
                    </dd>
                    <dd className="mt-1 text-sm text-pretty text-muted-foreground">
                        <Link href="/settings" className={textLink}>
                            Change it in the settings
                        </Link>
                    </dd>
                </dl>
            </div>

            {/* The same tile as in the menu. It lies in the corner of the page. */}
            <UserTile
                name={name}
                className="mt-auto -mr-(--page-x) -mb-(--page-bottom) aspect-square size-auto w-[50cqw] self-end overflow-hidden text-[32cqw] leading-none lg:w-[36cqw] lg:text-[24cqw]"
                letterClassName="motion-safe:animate-rise"
            />
        </>
    );
}
