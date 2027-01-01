"use client";

import { useState } from "react";
import {
    ChevronDownIcon,
    PencilIcon,
    PinIcon,
    Share2Icon,
    Trash2Icon,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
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
import { Field, FieldDescription, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import {
    Menu,
    MenuContent,
    MenuItem,
    MenuSeparator,
    MenuSwitchItem,
    MenuTrigger,
} from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";

function wait() {
    return new Promise<void>((resolve) => setTimeout(resolve, 1500));
}

export function MenuExamples() {
    const [isPinned, setIsPinned] = useState(true);

    return (
        <Menu>
            <MenuTrigger render={<Button variant="outline" />}>
                Photo course
                <ChevronDownIcon aria-hidden="true" />
            </MenuTrigger>
            <MenuContent>
                <MenuItem>
                    <PencilIcon />
                    Rename
                </MenuItem>
                <MenuItem disabled>
                    <Share2Icon />
                    Share
                </MenuItem>
                <MenuSwitchItem
                    checked={isPinned}
                    onCheckedChange={setIsPinned}
                >
                    <PinIcon />
                    Keep at the top
                </MenuSwitchItem>
                <MenuSeparator />
                <MenuItem>
                    <Trash2Icon />
                    Move to the trash
                </MenuItem>
            </MenuContent>
        </Menu>
    );
}

export function DialogExamples() {
    return (
        <div className="flex flex-wrap gap-3">
            <Dialog>
                <DialogTrigger render={<Button variant="outline" />}>
                    Rename note
                </DialogTrigger>
                <DialogContent>
                    <DialogHeader>
                        <DialogTitle>Rename note</DialogTitle>
                        <DialogDescription>
                            People with a shared link see the new name too.
                        </DialogDescription>
                    </DialogHeader>
                    <Field>
                        <FieldLabel>Name</FieldLabel>
                        <Input defaultValue="Photo course" autoComplete="off" />
                        <FieldDescription>
                            Up to 200 characters.
                        </FieldDescription>
                    </Field>
                    <DialogFooter>
                        <DialogClose render={<Button variant="outline" />}>
                            Cancel
                        </DialogClose>
                        <DialogClose render={<Button />}>Save name</DialogClose>
                    </DialogFooter>
                </DialogContent>
            </Dialog>

            <ConfirmDialog
                trigger={<Button variant="outline">Publish note</Button>}
                title="Publish this note?"
                description="Everyone with the link can read it. You can stop this at any time."
                confirmLabel="Publish note"
                onConfirm={() => {
                    toast.add({ type: "success", title: "Note published" });
                }}
            />

            <ConfirmDialog
                trigger={<Button variant="outline">Delete note</Button>}
                title="Delete this note for good?"
                description="The note and its files are removed. You cannot undo this."
                confirmLabel="Delete note"
                destructive
                onConfirm={async () => {
                    await wait();
                    toast.add({ type: "success", title: "Note deleted" });
                }}
            />

            <ConfirmDialog
                trigger={
                    <Button variant="outline">
                        Delete note, with an error
                    </Button>
                }
                title="Delete this note for good?"
                description="The note and its files are removed. You cannot undo this."
                confirmLabel="Delete note"
                destructive
                errorMessage="The note was not deleted. Please try again."
                onConfirm={async () => {
                    await wait();
                    throw new Error("Example of an action that fails");
                }}
            />
        </div>
    );
}
