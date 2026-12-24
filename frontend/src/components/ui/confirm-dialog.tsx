"use client";

import { useState } from "react";
import { AlertDialog as AlertDialogPrimitive } from "@base-ui/react/alert-dialog";
import { Alert, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
    DialogClose,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";

type ConfirmDialogProps = {
    /** The button that opens the dialog, such as <Button>Delete note</Button>. */
    trigger: React.ReactElement;

    /** A question that names the action, such as "Delete this note?" */
    title: string;

    /** What will happen, and if it can be undone. */
    description: string;

    /** The same words as the action, such as "Delete note". Do not use "OK" or "Yes". */
    confirmLabel: string;
    cancelLabel?: string;

    /** Use it for actions that delete something or cannot be undone. */
    destructive?: boolean;

    /** The dialog waits for it, and closes only when it worked. */
    onConfirm: () => void | Promise<void>;

    /** Shown when onConfirm fails. */
    errorMessage?: string;
};

/**
 * Asks the user before an important action. A click outside does not close it, so the user has to
 * choose. The focus starts on the safe button.
 */
function ConfirmDialog({
    trigger,
    title,
    description,
    confirmLabel,
    cancelLabel = "Cancel",
    destructive = false,
    onConfirm,
    errorMessage = "That did not work. Please try again.",
}: ConfirmDialogProps) {
    const [open, setOpen] = useState(false);
    const [status, setStatus] = useState<"ready" | "working" | "failed">(
        "ready",
    );
    const isWorking = status === "working";

    function handleOpenChange(nextOpen: boolean) {
        // The action has already started, so the user should see how it ends.
        if (isWorking) {
            return;
        }

        if (nextOpen) {
            setStatus("ready");
        }

        setOpen(nextOpen);
    }

    async function handleConfirm() {
        setStatus("working");

        try {
            await onConfirm();
            setStatus("ready");
            setOpen(false);
        } catch {
            setStatus("failed");
        }
    }

    return (
        <AlertDialogPrimitive.Root open={open} onOpenChange={handleOpenChange}>
            <AlertDialogPrimitive.Trigger render={trigger} />

            <DialogContent showCloseButton={!isWorking}>
                <DialogHeader>
                    <DialogTitle>{title}</DialogTitle>
                    <DialogDescription>{description}</DialogDescription>
                </DialogHeader>

                {status === "failed" && (
                    <Alert variant="error">
                        <AlertTitle>{errorMessage}</AlertTitle>
                    </Alert>
                )}

                <DialogFooter>
                    <DialogClose
                        disabled={isWorking}
                        render={<Button variant="outline" />}
                    >
                        {cancelLabel}
                    </DialogClose>

                    <Button
                        variant={destructive ? "destructive" : "default"}
                        loading={isWorking}
                        onClick={handleConfirm}
                    >
                        {confirmLabel}
                    </Button>
                </DialogFooter>
            </DialogContent>
        </AlertDialogPrimitive.Root>
    );
}

export { ConfirmDialog };
