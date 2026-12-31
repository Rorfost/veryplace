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
import { showServerError } from "@/lib/form-errors";
import { type Group, groupKinds } from "./group-kinds";
import { useDeleteTag, useGroups, useRenameTag } from "./group-queries";
import { tagSchema, type TagValues } from "./tag-schema";

type EditTagsDialogProps = { isOpen: boolean; onClose: () => void };

/** Renames and deletes tags. */
export function EditTagsDialog({ isOpen, onClose }: EditTagsDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>Edit tags</DialogTitle>
                </DialogHeader>

                <TagList />
            </DialogContent>
        </Dialog>
    );
}

function TagList() {
    const tags = useGroups("tag");
    const [renamedId, setRenamedId] = useState<string>();

    if (!tags.data?.length) {
        return (
            <p className="text-muted-foreground">You have no tags anymore.</p>
        );
    }

    return (
        <ul className="-mx-2 flex flex-col">
            {tags.data.map((tag) => (
                <li key={tag.id} className="not-last:border-b">
                    {tag.id === renamedId ? (
                        <RenameForm
                            tag={tag}
                            onClose={() => setRenamedId(undefined)}
                        />
                    ) : (
                        <TagLine
                            tag={tag}
                            onRename={() => setRenamedId(tag.id)}
                        />
                    )}
                </li>
            ))}
        </ul>
    );
}

type TagLineProps = { tag: Group; onRename: () => void };

function TagLine({ tag, onRename }: TagLineProps) {
    const remove = useDeleteTag(tag.id);

    return (
        <div className="flex min-h-14 items-center gap-1 pl-2">
            <p dir="auto" className="min-w-0 flex-1 truncate pr-2 font-medium">
                {tag.name}
            </p>

            <Button
                variant="ghost"
                size="icon"
                aria-label={`Rename ${tag.name}`}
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
                        aria-label={`Delete ${tag.name}`}
                        title="Delete"
                        className="text-muted-foreground"
                    >
                        <Trash2Icon aria-hidden="true" />
                    </Button>
                }
                title={`Delete the tag “${tag.name}”?`}
                description="The notes, tasks and bookmarks with it are not deleted. They only lose this tag."
                confirmLabel="Delete tag"
                destructive
                onConfirm={() => remove.mutateAsync()}
            />
        </div>
    );
}

type RenameFormProps = { tag: Group; onClose: () => void };

function RenameForm({ tag, onClose }: RenameFormProps) {
    const rename = useRenameTag(tag.id);

    const form = useForm<TagValues>({
        resolver: zodResolver(tagSchema),
        defaultValues: { name: tag.name },
    });
    const { errors } = form.formState;

    const save = form.handleSubmit(({ name }) =>
        rename.mutate(name, {
            onSuccess: onClose,
            onError: (error) =>
                showServerError(form, error, { TAG_NAME_TAKEN: "name" }),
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
                <FieldLabel className="sr-only">Name of the tag</FieldLabel>
                <Input
                    autoFocus
                    dir="auto"
                    autoComplete="off"
                    maxLength={groupKinds.tag.maxLength}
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
