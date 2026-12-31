import { useState } from "react";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { NewSecret } from "@/features/sharing/secrets/new-secret";

const SecretIcon = itemIcons.secret;

type SecretOfferProps = {
    secret: string;
    onSaveAsNote: () => void;
    onClose: () => void;
};

/** The only time that the box asks. Nothing left the browser before the user chooses. */
export function SecretOffer({
    secret,
    onSaveAsNote,
    onClose,
}: SecretOfferProps) {
    const [isOpen, setIsOpen] = useState(false);
    const [isDone, setIsDone] = useState(false);

    return (
        <div
            role="group"
            aria-label="This looks like a password"
            className="mt-3 flex flex-wrap items-center gap-x-4 gap-y-3 rounded-xl border bg-card p-4 motion-safe:animate-appear"
        >
            <SecretIcon
                aria-hidden="true"
                className="size-5 shrink-0 text-muted-foreground"
            />
            <div className="min-w-0 flex-1 basis-60">
                <p className="font-medium">
                    This looks like a password or a card number
                </p>
                <p className="text-sm text-pretty text-muted-foreground">
                    We did not save it. A secret link is locked, and opens only
                    one time.
                </p>
            </div>

            <div className="flex flex-wrap gap-2">
                <Button size="sm" onClick={() => setIsOpen(true)}>
                    Make a secret link
                </Button>
                <Button size="sm" variant="outline" onClick={onSaveAsNote}>
                    Save as a note
                </Button>
                <Button size="sm" variant="ghost" onClick={onClose}>
                    Do not save
                </Button>
            </div>

            <Dialog
                open={isOpen}
                onOpenChange={setIsOpen}
                // It stays here while it closes, so it can fade out.
                onOpenChangeComplete={(open) => !open && isDone && onClose()}
            >
                <DialogContent className="max-w-lg">
                    <DialogHeader>
                        <DialogTitle>New secret</DialogTitle>
                    </DialogHeader>
                    <NewSecret
                        secret={secret}
                        onCreated={() => setIsDone(true)}
                    />
                </DialogContent>
            </Dialog>
        </div>
    );
}
