import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { z } from "zod";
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
import { showServerError } from "@/lib/form-errors";
import { MAX_NAME } from "../collection-schema";
import { useMoveThing, useSections } from "../mutations";
import type { Collection, PlacedThing, Section } from "../queries";
import { toRows } from "./rows";

const sectionSchema = z.object({
    title: z.string().trim().min(1, "Enter a name for the section."),
});

type SectionValues = z.infer<typeof sectionSchema>;

type DialogProps = { isOpen: boolean; onClose: () => void };

type SectionDialogProps = DialogProps & {
    collectionId: string;
    /** The one that gets another name. Without it, this makes a new section. */
    section?: Section;
};

/** The name of a heading. */
export function SectionDialog({
    isOpen,
    onClose,
    ...form
}: SectionDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>
                        {form.section ? "Rename section" : "New section"}
                    </DialogTitle>
                </DialogHeader>

                <SectionForm {...form} onClose={onClose} />
            </DialogContent>
        </Dialog>
    );
}

function SectionForm({
    collectionId,
    section,
    onClose,
}: Omit<SectionDialogProps, "isOpen">) {
    const { create, change } = useSections(collectionId);

    const form = useForm<SectionValues>({
        resolver: zodResolver(sectionSchema),
        defaultValues: { title: section?.title ?? "" },
    });
    const { errors, isSubmitting } = form.formState;

    const submit = form.handleSubmit(async ({ title }) => {
        try {
            await (section
                ? change.mutateAsync({ sectionId: section.id, title })
                : create.mutateAsync({ title }));
            onClose();
        } catch (error) {
            showServerError(form, error as never, {});
        }
    });

    return (
        <Form form={form} onSubmit={submit}>
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.title !== undefined}>
                <FieldLabel>Name</FieldLabel>
                <Input
                    autoFocus
                    dir="auto"
                    autoComplete="off"
                    placeholder="Day 1"
                    maxLength={MAX_NAME}
                    {...form.register("title")}
                />
                <FieldError>{errors.title?.message}</FieldError>
            </Field>

            <DialogFooter>
                <Button type="button" variant="outline" onClick={onClose}>
                    Cancel
                </Button>
                <Button type="submit" loading={isSubmitting}>
                    {section ? "Save name" : "Create section"}
                </Button>
            </DialogFooter>
        </Form>
    );
}

type MoveToSectionDialogProps = DialogProps & {
    collection: Collection;
    thing: PlacedThing;
};

/** Without dragging, because a long list is hard to drag through. */
export function MoveToSectionDialog({
    collection,
    thing,
    isOpen,
    onClose,
}: MoveToSectionDialogProps) {
    const move = useMoveThing(collection.id);
    const rows = toRows(collection).filter(({ id }) => id !== thing.placeId);

    /** To the end of the section. */
    function moveTo(sectionId: string | null) {
        const last = rows.findLast((row) =>
            row.section
                ? row.section.id === sectionId
                : row.thing?.sectionId === sectionId,
        );

        move.mutate({ placeId: thing.placeId, after: last });
        onClose();
    }

    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>Move to section</DialogTitle>
                </DialogHeader>

                <ul className="-mx-3 max-h-80 overflow-y-auto overscroll-contain">
                    {[{ id: null, title: "No section" }, ...collection.sections]
                        .filter(({ id }) => id !== thing.sectionId)
                        .map(({ id, title }) => (
                            <li key={id}>
                                <Button
                                    variant="ghost"
                                    onClick={() => moveTo(id)}
                                    className="w-full min-w-0 justify-start px-3"
                                >
                                    <span dir="auto" className="truncate">
                                        {title}
                                    </span>
                                </Button>
                            </li>
                        ))}
                </ul>
            </DialogContent>
        </Dialog>
    );
}
