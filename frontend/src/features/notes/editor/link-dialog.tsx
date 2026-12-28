"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import type { Editor } from "@tiptap/react";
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
import { Form } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { toLinkAddress } from "./link-address";
import { linkSchema, type LinkValues } from "./link-schema";

type LinkDialogProps = {
    editor: Editor;
    isOpen: boolean;
    onClose: () => void;
};

/** Gives the chosen words a link, or changes the link at the cursor. */
export function LinkDialog({ editor, isOpen, onClose }: LinkDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent finalFocus={() => editor.view.dom}>
                <LinkForm editor={editor} onClose={onClose} />
            </DialogContent>
        </Dialog>
    );
}

function LinkForm({ editor, onClose }: Omit<LinkDialogProps, "isOpen">) {
    const current: string = editor.getAttributes("link").href ?? "";

    const form = useForm<LinkValues>({
        resolver: zodResolver(linkSchema),
        defaultValues: { address: current },
    });
    const { errors } = form.formState;

    const save = form.handleSubmit(({ address: typed }) => {
        const href = toLinkAddress(typed)!;
        const chain = editor.chain();

        if (editor.state.selection.empty && !current) {
            // Without chosen words, the address itself becomes the text.
            chain
                .insertContent({
                    type: "text",
                    text: typed.trim(),
                    marks: [{ type: "link", attrs: { href } }],
                })
                .unsetMark("link");
        } else {
            chain.extendMarkRange("link").setLink({ href });
        }

        chain.run();
        onClose();
    });

    return (
        <>
            <DialogHeader>
                <DialogTitle>
                    {current ? "Change the link" : "Add a link"}
                </DialogTitle>
            </DialogHeader>

            <Form form={form} onSubmit={save}>
                <Field invalid={errors.address !== undefined}>
                    <FieldLabel>Address</FieldLabel>
                    <Input
                        inputMode="url"
                        autoComplete="off"
                        autoCapitalize="none"
                        spellCheck={false}
                        placeholder="example.com"
                        {...form.register("address")}
                    />
                    <FieldError>{errors.address?.message}</FieldError>
                </Field>

                <DialogFooter>
                    <Button type="button" variant="outline" onClick={onClose}>
                        Cancel
                    </Button>
                    <Button type="submit">Save link</Button>
                </DialogFooter>
            </Form>
        </>
    );
}
