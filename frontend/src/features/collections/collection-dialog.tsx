import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { showServerError } from "@/lib/form-errors";
import {
    collectionSchema,
    MAX_DESCRIPTION,
    MAX_NAME,
} from "./collection-schema";
import {
    type CollectionValues,
    useChangeCollection,
    useCreateCollection,
} from "./mutations";
import type { Collection } from "./queries";

type DialogProps = { isOpen: boolean; onClose: () => void };

type NewCollectionDialogProps = DialogProps & {
    onCreated: (collection: Collection) => void;
};

/** Makes a collection from a name. */
export function NewCollectionDialog({
    isOpen,
    onClose,
    onCreated,
}: NewCollectionDialogProps) {
    const create = useCreateCollection();

    return (
        <CollectionDialog
            isOpen={isOpen}
            onClose={onClose}
            title="New collection"
            saveLabel="Create collection"
            values={{ name: "", description: "" }}
            save={async (values) => onCreated(await create.mutateAsync(values))}
        />
    );
}

/** Changes the name and the description. */
export function EditCollectionDialog({
    collection,
    ...dialog
}: DialogProps & { collection: Collection }) {
    const change = useChangeCollection(collection.id);

    return (
        <CollectionDialog
            {...dialog}
            title="Edit collection"
            saveLabel="Save changes"
            values={{
                name: collection.name,
                description: collection.description ?? "",
            }}
            save={({ name, description }) =>
                change.mutateAsync({ name, description: description || null })
            }
        />
    );
}

type CollectionDialogProps = DialogProps &
    CollectionFormProps & { title: string };

function CollectionDialog({ isOpen, title, ...form }: CollectionDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && form.onClose()}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>{title}</DialogTitle>
                </DialogHeader>

                <CollectionForm {...form} />
            </DialogContent>
        </Dialog>
    );
}

type CollectionFormProps = {
    values: CollectionValues;
    saveLabel: string;
    save: (values: CollectionValues) => Promise<unknown>;
    onClose: () => void;
};

function CollectionForm({
    values,
    saveLabel,
    save,
    onClose,
}: CollectionFormProps) {
    const form = useForm<CollectionValues>({
        resolver: zodResolver(collectionSchema),
        defaultValues: values,
    });
    const { errors, isSubmitting } = form.formState;

    const submit = form.handleSubmit(async (values) => {
        try {
            await save(values);
            onClose();
        } catch (error) {
            showServerError(form, error as never, {
                COLLECTION_NAME_TAKEN: "name",
            });
        }
    });

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.name !== undefined}>
                <FieldLabel>Name</FieldLabel>
                <Input
                    autoFocus
                    dir="auto"
                    autoComplete="off"
                    placeholder="Photo course"
                    maxLength={MAX_NAME}
                    {...form.register("name")}
                />
                <FieldError>{errors.name?.message}</FieldError>
            </Field>

            <Field invalid={errors.description !== undefined}>
                <FieldLabel>What is it about? (optional)</FieldLabel>
                <Textarea
                    dir="auto"
                    maxLength={MAX_DESCRIPTION}
                    className="field-sizing-content max-h-60 min-h-20"
                    {...form.register("description")}
                />
                <FieldError>{errors.description?.message}</FieldError>
            </Field>

            <DialogFooter>
                <Button type="button" variant="outline" onClick={onClose}>
                    Cancel
                </Button>
                <Button type="submit" loading={isSubmitting}>
                    {saveLabel}
                </Button>
            </DialogFooter>
        </Form>
    );
}
