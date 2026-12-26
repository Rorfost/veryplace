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
import { UserTile } from "@/components/user-tile";
import { showServerError } from "@/lib/form-errors";
import { textLink } from "../form-parts";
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

            {/* What other people see. It follows the input below. */}
            <div className="mt-8 flex max-w-xl items-center gap-5 rounded-xl border bg-card p-5 sm:p-6">
                <UserTile
                    name={name}
                    className="size-16 text-3xl sm:size-20 sm:text-4xl"
                    letterClassName="motion-safe:animate-rise"
                />
                <div className="min-w-0">
                    <p className="truncate font-display text-2xl font-bold tracking-tight">
                        {name || "Your name"}
                    </p>
                    <p className="text-pretty text-muted-foreground">
                        People see this when you share something with them.
                    </p>
                </div>
            </div>

            <div className="mt-10 flex max-w-xl flex-col gap-10">
                <Form form={form} onSubmit={submit}>
                    <FormError>{errors.root?.server?.message}</FormError>

                    <Field invalid={errors.name !== undefined}>
                        <FieldLabel>Name</FieldLabel>
                        <Input
                            autoComplete="name"
                            // Without it, the input stays empty until React is ready.
                            defaultValue={account.name}
                            {...form.register("name")}
                        />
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
                    <dd className="text-sm">
                        <Link
                            href="/settings"
                            className={cn(
                                textLink,
                                "inline-flex min-h-11 items-center",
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
