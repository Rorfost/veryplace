import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Form, FormError } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { FolderPicker } from "@/features/groups/folder-picker";
import { TagPicker } from "@/features/groups/tag-picker";
import { showServerError } from "@/lib/form-errors";
import { useChangeBookmark } from "./mutations";
import type { Bookmark } from "./queries";
import {
    bookmarkSchema,
    type BookmarkValues,
    MAX_DESCRIPTION,
    MAX_TITLE,
    toBookmarkChange,
    toBookmarkValues,
    urlErrors,
} from "./schemas";

type EditBookmarkDialogProps = {
    bookmark: Bookmark;
    isOpen: boolean;
    onClose: () => void;
};

/** Changes everything about one bookmark. */
export function EditBookmarkDialog({
    bookmark,
    isOpen,
    onClose,
}: EditBookmarkDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>Edit bookmark</DialogTitle>
                </DialogHeader>

                {/* The key gives every bookmark its own form, so two of them never mix. */}
                <EditForm
                    key={bookmark.id}
                    bookmark={bookmark}
                    onClose={onClose}
                />
            </DialogContent>
        </Dialog>
    );
}

type EditFormProps = Omit<EditBookmarkDialogProps, "isOpen">;

function EditForm({ bookmark, onClose }: EditFormProps) {
    const change = useChangeBookmark(bookmark.id);
    const form = useForm<BookmarkValues>({
        resolver: zodResolver(bookmarkSchema),
        defaultValues: toBookmarkValues(bookmark),
    });
    const { errors } = form.formState;

    const save = form.handleSubmit((values) =>
        change.mutate(toBookmarkChange(values), {
            onSuccess: onClose,
            onError: (error) => showServerError(form, error, urlErrors),
        }),
    );

    return (
        <Form form={form} onSubmit={save}>
            <FormError>{errors.root?.server?.message}</FormError>

            <Field invalid={errors.title !== undefined}>
                <FieldLabel>Title</FieldLabel>
                <Input
                    dir="auto"
                    autoComplete="off"
                    maxLength={MAX_TITLE}
                    {...form.register("title")}
                />
                <FieldError>{errors.title?.message}</FieldError>
                <FieldDescription>
                    Leave it empty to use the title of the website.
                </FieldDescription>
            </Field>

            <Field invalid={errors.url !== undefined}>
                <FieldLabel>Address</FieldLabel>
                <Input
                    type="text"
                    inputMode="url"
                    autoComplete="off"
                    autoCapitalize="none"
                    autoCorrect="off"
                    spellCheck={false}
                    {...form.register("url")}
                />
                <FieldError>{errors.url?.message}</FieldError>
            </Field>

            <Field invalid={errors.description !== undefined}>
                <FieldLabel>Description</FieldLabel>
                <Textarea
                    dir="auto"
                    maxLength={MAX_DESCRIPTION}
                    className="field-sizing-content max-h-60 min-h-20"
                    {...form.register("description")}
                />
                <FieldError>{errors.description?.message}</FieldError>
            </Field>

            <div className="-mt-1 -ml-2.5 flex flex-col items-start">
                <Controller
                    control={form.control}
                    name="folderId"
                    render={({ field }) => (
                        <FolderPicker
                            kind="bookmarkFolder"
                            folderId={field.value}
                            onChoose={field.onChange}
                        />
                    )}
                />
                <Controller
                    control={form.control}
                    name="tagIds"
                    render={({ field }) => (
                        <TagPicker
                            tagIds={field.value}
                            onChoose={field.onChange}
                        />
                    )}
                />
            </div>

            <DialogFooter>
                <Button type="button" variant="outline" onClick={onClose}>
                    Cancel
                </Button>
                <Button type="submit" loading={change.isPending}>
                    Save changes
                </Button>
            </DialogFooter>
        </Form>
    );
}
