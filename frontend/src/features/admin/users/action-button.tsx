import { useState } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Dialog,
    DialogClose,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
    DialogTrigger,
} from "@/components/ui/dialog";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Textarea } from "@/components/ui/textarea";
import { useAccount } from "@/features/account/session/login-watcher";
import {
    AccountForPasswordManager,
    CurrentPasswordField,
} from "@/features/account/settings/current-password-field";
import { reportReasons } from "@/features/sharing/report/reasons";
import { fileSize } from "@/lib/file-size";
import { showServerError } from "@/lib/form-errors";
import { textOf } from "./action-texts";
import { useChangeUser } from "./mutations";
import type { UserAction, UserDetails } from "./queries";
import {
    isDeletion,
    needsPassword,
    needsReason,
    userActionSchema,
    type UserActionValues,
} from "./schemas";

/** The same ones as in a report, but the admin knows what they mean. */
const blockReasons = reportReasons.map(({ value, label }) => ({
    value,
    label,
}));

/** The owner of a profile reads the reason, so "Something else" would not help. */
const profileReasons = blockReasons.filter(({ value }) => value !== "OTHER");

const MB = 1024 * 1024;

const storageLimits = [
    { value: "", label: "Like everybody" },
    ...[0, 50, 250, 500, 1024, 2048, 5120].map((megabytes) => ({
        value: String(megabytes * MB),
        label: megabytes === 0 ? "No new files" : fileSize(megabytes * MB),
    })),
];

type ActionButtonProps = {
    action: UserAction;
    details: UserDetails;
    /** Only to log out one device. */
    device?: { id: string; name: string };
    onDone: (title: string) => void;
};

/** Asks before it changes the account of a user. The note is for the history. */
export function ActionButton({
    action,
    details,
    device,
    onDone,
}: ActionButtonProps) {
    const [isOpen, setIsOpen] = useState(false);
    const text = textOf(action, details);
    const change = useChangeUser(details.account.user.id);

    function handleOpenChange(nextOpen: boolean) {
        // The action is already on its way, so the admin should see how it ends.
        if (!change.isPending) {
            setIsOpen(nextOpen);
        }
    }

    return (
        <Dialog open={isOpen} onOpenChange={handleOpenChange}>
            <DialogTrigger
                render={
                    <Button
                        variant="outline"
                        size={device ? "sm" : undefined}
                    />
                }
            >
                {text.button}{" "}
                {device && <span className="sr-only">{device.name}</span>}
            </DialogTrigger>

            <DialogContent
                showCloseButton={!change.isPending}
                className="max-w-lg"
            >
                <DialogHeader>
                    <DialogTitle>{text.title}</DialogTitle>
                    <DialogDescription>{text.description}</DialogDescription>
                </DialogHeader>

                {/* It is new each time that the dialog opens, so it never keeps a password. */}
                <ActionForm
                    action={action}
                    details={details}
                    deviceId={device?.id}
                    change={change}
                    onDone={() => {
                        setIsOpen(false);
                        onDone(text.done);
                    }}
                />
            </DialogContent>
        </Dialog>
    );
}

type ActionFormProps = {
    action: UserAction;
    details: UserDetails;
    deviceId?: string;
    change: ReturnType<typeof useChangeUser>;
    onDone: () => void;
};

function ActionForm({
    action,
    details,
    deviceId,
    change,
    onDone,
}: ActionFormProps) {
    const { email } = useAccount();
    const { user, oldUsernames } = details.account;
    const { button, isDestructive } = textOf(action, details);

    const usernames = [user.username, ...oldUsernames].filter(
        (username) => username !== null,
    );

    const form = useForm<UserActionValues>({
        resolver: zodResolver(userActionSchema(action)),
        defaultValues: {
            reason: null,
            username: usernames[0] ?? "",
            storageLimit: limitNow(details),
            note: "",
            currentPassword: "",
        },
    });
    const { errors } = form.formState;

    const submit = form.handleSubmit((values) =>
        change.mutate(
            {
                action,
                ...(needsReason(action) &&
                    values.reason && { reason: values.reason }),
                ...(action === "CHANGE_STORAGE_LIMIT" &&
                    values.storageLimit && {
                        storageLimitBytes: Number(values.storageLimit),
                    }),
                ...(action === "REMOVE_USERNAME" && {
                    username: values.username,
                }),
                ...(deviceId && { deviceId }),
                ...(values.note && { note: values.note }),
                ...(needsPassword(action) && {
                    currentPassword: values.currentPassword,
                }),
            },
            {
                onSuccess: onDone,
                onError: (error) =>
                    showServerError(form, error, {
                        WRONG_CURRENT_PASSWORD: "currentPassword",
                    }),
            },
        ),
    );

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{errors.root?.server?.message}</FormError>

            {needsReason(action) && (
                <Field invalid={errors.reason !== undefined}>
                    <FieldLabel>Why? The user reads this.</FieldLabel>
                    <Controller
                        control={form.control}
                        name="reason"
                        render={({ field }) => (
                            <ChoiceGroup
                                ref={field.ref}
                                options={
                                    action === "BLOCK"
                                        ? blockReasons
                                        : profileReasons
                                }
                                value={field.value}
                                onValueChange={field.onChange}
                            />
                        )}
                    />
                    <FieldError>{errors.reason?.message}</FieldError>
                </Field>
            )}

            {action === "CHANGE_STORAGE_LIMIT" && (
                <Field>
                    <FieldLabel>Space</FieldLabel>
                    <Controller
                        control={form.control}
                        name="storageLimit"
                        render={({ field }) => (
                            <ChoiceGroup
                                ref={field.ref}
                                options={storageLimits}
                                value={field.value}
                                onValueChange={field.onChange}
                            />
                        )}
                    />
                </Field>
            )}

            {action === "REMOVE_USERNAME" && (
                <Field>
                    <FieldLabel>Which username?</FieldLabel>
                    <Controller
                        control={form.control}
                        name="username"
                        render={({ field }) => (
                            <ChoiceGroup
                                ref={field.ref}
                                options={usernames.map((username) => ({
                                    value: username,
                                    label: username,
                                }))}
                                value={field.value}
                                onValueChange={field.onChange}
                            />
                        )}
                    />
                </Field>
            )}

            <Field invalid={errors.note !== undefined}>
                <FieldLabel>
                    {isDeletion(action) ? "Why?" : "Note (optional)"}
                </FieldLabel>
                <Textarea
                    rows={2}
                    className="min-h-20"
                    {...form.register("note")}
                />
                <FieldDescription>
                    Only for the history. The user never sees it.
                </FieldDescription>
                <FieldError>{errors.note?.message}</FieldError>
            </Field>

            {needsPassword(action) && (
                <>
                    <AccountForPasswordManager email={email} />
                    <CurrentPasswordField
                        error={errors.currentPassword}
                        {...form.register("currentPassword")}
                    />
                </>
            )}

            <DialogFooter>
                <DialogClose
                    disabled={change.isPending}
                    render={<Button variant="outline" />}
                >
                    Cancel
                </DialogClose>
                <Button
                    type="submit"
                    variant={isDestructive ? "destructive" : "default"}
                    loading={change.isPending}
                >
                    {button}
                </Button>
            </DialogFooter>
        </Form>
    );
}

function limitNow({ files }: UserDetails) {
    return files.hasOwnLimit ? String(files.maxBytes) : "";
}
