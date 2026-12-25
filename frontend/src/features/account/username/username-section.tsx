"use client";

import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Field, FieldDescription, FieldLabel } from "@/components/ui/field";
import { Form } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toast";
import { toLongDate } from "@/lib/long-date";
import { FormError } from "../form-parts";
import { useChangeUsername } from "../mutations";
import { useUsernameDetails } from "../queries";
import { useAccount } from "../session/login-watcher";
import { useUsernameForm } from "./use-username-form";
import { PublicAddress, UsernameField } from "./username-field";

const saySaved = () => toast.add({ type: "success", title: "Username saved" });

/**
 * The username in the profile. Until we know more, it looks as if a change is possible, because this
 * is almost always true. The backend checks it again.
 */
export function UsernameSection() {
    const username = useAccount().username ?? "";
    const details = useUsernameDetails().data;

    const { form, typed, check, submit, change } = useUsernameForm(
        username,
        saySaved,
    );
    const { errors } = form.formState;
    const isChanged = typed.trim().toLowerCase() !== username;

    if (details?.oldUsername && details.nextChangeAt) {
        return (
            <ChangedUsername
                username={username}
                oldUsername={details.oldUsername}
                nextChangeAt={details.nextChangeAt}
                takesFocus={change.isSuccess}
            />
        );
    }

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <UsernameField
                typed={typed}
                check={isChanged ? check : undefined}
                error={errors.username}
                defaultValue={username}
                {...form.register("username")}
            />

            {isChanged && (
                <p className="text-sm text-pretty text-muted-foreground">
                    After the change, <Name>{username}</Name> still belongs to
                    you, and nobody else can take it. You can choose another
                    username only after 30 days.
                </p>
            )}

            <Button
                type="submit"
                loading={change.isPending}
                className="self-start"
            >
                Save username
            </Button>
        </Form>
    );
}

type ChangedUsernameProps = {
    username: string;
    oldUsername: string;
    nextChangeAt: string;
    /** After a change, because the button that had the focus is gone. */
    takesFocus: boolean;
};

/** After a change, the user can only go back to the old username for 30 days. */
function ChangedUsername({
    username,
    oldUsername,
    nextChangeAt,
    takesFocus,
}: ChangedUsernameProps) {
    const change = useChangeUsername();

    async function takeOldUsernameBack() {
        await change.mutateAsync({ username: oldUsername });
        saySaved();
    }

    return (
        <div className="flex flex-col gap-5">
            <Field>
                <FieldLabel>Username</FieldLabel>
                <Input readOnly value={username} autoFocus={takesFocus} />
                <PublicAddress username={username} />
                <FieldDescription>
                    You can choose a new one after {toLongDate(nextChangeAt)}.
                    Your old username <Name>{oldUsername}</Name> still belongs
                    to you, and nobody else can take it.
                </FieldDescription>
            </Field>

            <ConfirmDialog
                trigger={
                    <Button variant="outline" className="self-start">
                        Take old username back
                    </Button>
                }
                title="Take your old username back?"
                description={`Your username will be ${oldUsername} again. ${username} still belongs to you too. You can choose a new one only after 30 days.`}
                confirmLabel="Take it back"
                onConfirm={takeOldUsernameBack}
            />
        </div>
    );
}

function Name({ children }: { children: string }) {
    return (
        <strong className="font-medium wrap-anywhere text-foreground">
            {children}
        </strong>
    );
}
