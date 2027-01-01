"use client";

import Link from "next/link";
import { cn } from "cn";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { PageHeading } from "@/components/page-heading";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toast";
import { PublicProfileSection } from "@/features/public-profile/public-profile-section";
import { showServerError } from "@/lib/form-errors";
import { textLink } from "../form-parts";
import { useUpdateAccount } from "../mutations";
import { profileSchema, type ProfileValues } from "../schemas";
import { useAccount } from "../session/login-watcher";
import { UsernameSection } from "../username/username-section";
import { ProfileCard } from "./profile-card";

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

            <ProfileCard name={name} />

            <div className="mt-10 flex max-w-xl flex-col gap-10">
                <PublicProfileSection />

                <Form form={form} onSubmit={submit} className="max-w-md">
                    <FormError>{errors.root?.server?.message}</FormError>

                    <Field invalid={errors.name !== undefined}>
                        <FieldLabel>Name</FieldLabel>
                        <div className="flex gap-2">
                            <Input
                                autoComplete="name"
                                // Without it, the input stays empty until React is ready.
                                defaultValue={account.name}
                                {...form.register("name")}
                            />
                            <Button type="submit" loading={update.isPending}>
                                Save name
                            </Button>
                        </div>
                        <FieldError>{errors.name?.message}</FieldError>
                    </Field>
                </Form>

                <UsernameSection />

                <dl>
                    <dt className="font-medium">Email</dt>
                    <dd className="mt-1 text-lg wrap-anywhere">
                        {account.email}
                    </dd>
                    <dd className="text-sm">
                        <Link
                            href="/settings"
                            className={cn(
                                textLink,
                                "inline-flex min-h-control items-center",
                            )}
                        >
                            Change it in the settings
                        </Link>
                    </dd>
                </dl>
            </div>
        </>
    );
}
