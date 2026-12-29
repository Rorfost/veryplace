import { zodResolver } from "@hookform/resolvers/zod";
import { LockKeyholeIcon } from "lucide-react";
import { useForm } from "react-hook-form";
import { Leaf, Shelf } from "@/components/leaf";
import { MainHeading } from "@/components/main-heading";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { useAccount } from "@/features/account/session/login-watcher";
import {
    AccountForPasswordManager,
    CurrentPasswordField,
} from "@/features/account/settings/current-password-field";
import { showServerError } from "@/lib/form-errors";
import {
    openAdminAreaSchema,
    type OpenAdminAreaValues,
    useOpenAdminArea,
} from "./admin-access";

/** In place of every page of the admin area until the admin opens it. */
export function LockedAdminArea() {
    const { hasPassword } = useAccount();

    return (
        <div className="my-auto flex w-full max-w-160 flex-col items-start gap-6">
            <Shelf className="mb-2 w-full">
                <Leaf position="up">
                    <LockKeyholeIcon />
                </Leaf>
            </Shelf>

            <MainHeading className="text-5xl">Admin area</MainHeading>

            {hasPassword ? (
                <>
                    <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                        It is open only in this browser. It locks after 30
                        minutes without use, and after 8 hours at the latest.
                    </p>
                    <OpenAdminAreaForm />
                </>
            ) : (
                <>
                    <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                        This area needs your password, but you log in with
                        Google and have none yet. Choose one in the settings,
                        and then come back.
                    </p>
                    <ButtonLink href="/settings" size="lg">
                        Go to the settings
                    </ButtonLink>
                </>
            )}
        </div>
    );
}

function OpenAdminAreaForm() {
    const { email } = useAccount();
    const open = useOpenAdminArea();

    const form = useForm<OpenAdminAreaValues>({
        resolver: zodResolver(openAdminAreaSchema),
        defaultValues: { password: "", code: "" },
    });

    const { errors } = form.formState;

    const submit = form.handleSubmit((values) =>
        open.mutate(values, {
            onError: (error) => showServerError(form, error),
        }),
    );

    return (
        <Form form={form} onSubmit={submit} className="w-full max-w-md">
            <FormError>{errors.root?.server?.message}</FormError>

            <AccountForPasswordManager email={email} />

            <CurrentPasswordField
                autoFocus
                error={errors.password}
                {...form.register("password")}
            />

            <Field invalid={errors.code !== undefined}>
                <FieldLabel>Code</FieldLabel>
                <Input
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    className="tabular-nums"
                    {...form.register("code")}
                />
                <FieldDescription>
                    The 6 digits that your authenticator app shows right now.
                </FieldDescription>
                <FieldError>{errors.code?.message}</FieldError>
            </Field>

            <div className="flex flex-wrap gap-3">
                <Button type="submit" size="lg" loading={open.isPending}>
                    Open
                </Button>
                <ButtonLink href="/dashboard" variant="outline" size="lg">
                    Go to the start page
                </ButtonLink>
            </div>
        </Form>
    );
}
