"use client";

import { useState } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { PencilIcon, Trash2Icon } from "lucide-react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import {
    Dialog,
    DialogContent,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { countOf } from "@/lib/count-of";
import { showServerError } from "@/lib/form-errors";
import { type Group, type GroupKind, groupKinds } from "./group-kinds";
import { useDeleteGroup, useGroups, useRenameGroup } from "./group-queries";
import { groupSchema, type GroupValues } from "./group-schema";

type EditGroupsDialogProps = {
    kind: GroupKind;
    isOpen: boolean;
    onClose: () => void;
};

/** Renames and deletes folders or tags. */
export function EditGroupsDialog({
    kind,
    isOpen,
    onClose,
}: EditGroupsDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>{groupKinds[kind].edit}</DialogTitle>
                </DialogHeader>

                <GroupList kind={kind} />
            </DialogContent>
        </Dialog>
    );
}

function GroupList({ kind }: { kind: GroupKind }) {
    const { word } = groupKinds[kind];
    const groups = useGroups(kind);
    const [renamedId, setRenamedId] = useState<string>();

    if (!groups.data?.length) {
        return (
            <p className="text-muted-foreground">
                You have no {word}s anymore.
            </p>
        );
    }

    return (
        <ul className="-mx-2 flex flex-col">
            {groups.data.map((group) => (
                <li key={group.id} className="not-last:border-b">
                    {group.id === renamedId ? (
                        <RenameForm
                            kind={kind}
                            group={group}
                            onClose={() => setRenamedId(undefined)}
                        />
                    ) : (
                        <GroupLine
                            kind={kind}
                            group={group}
                            onRename={() => setRenamedId(group.id)}
                        />
                    )}
                </li>
            ))}
        </ul>
    );
}

type GroupLineProps = {
    kind: GroupKind;
    group: Group;
    onRename: () => void;
};

function GroupLine({ kind, group, onRename }: GroupLineProps) {
    const { word, thing, afterDelete } = groupKinds[kind];
    const remove = useDeleteGroup(kind, group.id);

    return (
        <div className="flex min-h-14 items-center gap-1 pl-2">
            <p className="min-w-0 flex-1 pr-2">
                <span dir="auto" className="block truncate font-medium">
                    {group.name}
                </span>
                {group.count !== undefined && (
                    <span className="block text-sm text-muted-foreground tabular-nums">
                        {countOf(group.count, thing)}
                    </span>
                )}
            </p>

            <Button
                variant="ghost"
                size="icon"
                aria-label={`Rename ${group.name}`}
                title="Rename"
                className="text-muted-foreground"
                onClick={onRename}
            >
                <PencilIcon aria-hidden="true" />
            </Button>

            <ConfirmDialog
                trigger={
                    <Button
                        variant="ghost"
                        size="icon"
                        aria-label={`Delete ${group.name}`}
                        title="Delete"
                        className="text-muted-foreground"
                    >
                        <Trash2Icon aria-hidden="true" />
                    </Button>
                }
                title={`Delete the ${word} “${group.name}”?`}
                description={afterDelete}
                confirmLabel={`Delete ${word}`}
                destructive
                onConfirm={() => remove.mutateAsync()}
            />
        </div>
    );
}

type RenameFormProps = {
    kind: GroupKind;
    group: Group;
    onClose: () => void;
};

function RenameForm({ kind, group, onClose }: RenameFormProps) {
    const { word, maxLength, nameTaken } = groupKinds[kind];
    const rename = useRenameGroup(kind, group.id);

    const form = useForm<GroupValues>({
        resolver: zodResolver(groupSchema(kind)),
        defaultValues: { name: group.name },
    });
    const { errors } = form.formState;

    const save = form.handleSubmit(({ name }) =>
        rename.mutate(name, {
            onSuccess: onClose,
            onError: (error) =>
                showServerError(form, error, { [nameTaken]: "name" }),
        }),
    );

    function closeWithEscape(event: React.KeyboardEvent) {
        if (event.key === "Escape") {
            // Only the form closes, and not the whole dialog.
            event.stopPropagation();
            onClose();
        }
    }

    return (
        <Form
            form={form}
            onSubmit={save}
            onKeyDown={closeWithEscape}
            className="gap-3 px-2 py-3"
        >
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.name !== undefined}>
                <FieldLabel className="sr-only">Name of the {word}</FieldLabel>
                <Input
                    autoFocus
                    dir="auto"
                    autoComplete="off"
                    maxLength={maxLength}
                    onFocus={(event) => event.target.select()}
                    {...form.register("name")}
                />
                <FieldError>{errors.name?.message}</FieldError>
            </Field>

            <div className="flex gap-2">
                <Button type="submit" size="sm" loading={rename.isPending}>
                    Save name
                </Button>
                <Button
                    type="button"
                    size="sm"
                    variant="ghost"
                    onClick={onClose}
                >
                    Cancel
                </Button>
            </div>
        </Form>
    );
}
