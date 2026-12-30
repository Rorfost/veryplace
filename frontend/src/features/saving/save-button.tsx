import { useState } from "react";
import { cn } from "cn";
import { CopyPlusIcon } from "lucide-react";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import {
    Dialog,
    DialogClose,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { ABOUT_THE_COPY, LeftOut, OpenCopy } from "./saved-copy-parts";
import { type CopySource, type SavedCopy, useSaveCopy } from "./use-save-copy";
import { rememberWantedCopy } from "./wanted-copy";

const LABEL = "Save to my VeryPlace";

type SaveButtonProps = {
    source: CopySource;
    /** What the visitor saves. It is in the texts of the window. */
    name: string;
    /** "row" is only an icon, for one thing in a list. "line" is small and quiet, next to a text. */
    look?: "button" | "line" | "row";
    size?: "default" | "lg";
};

/** Saves a private copy of something that another person shares, and says what happened. */
export function SaveButton({
    source,
    name,
    look = "button",
    size = "default",
}: SaveButtonProps) {
    const save = useSaveCopy();
    const [isOpen, setIsOpen] = useState(false);
    const needsLogin = save.error?.status === 401;

    function saveNow() {
        save.mutate(source, {
            onError: ({ status }) => {
                if (status === 401 && "visitKey" in source) {
                    rememberWantedCopy({ ...source, name });
                }
            },
            onSettled: () => setIsOpen(true),
        });
    }

    return (
        <>
            {look === "row" ? (
                <Button
                    variant="ghost"
                    size="icon"
                    aria-label={`Save ${name} to my VeryPlace`}
                    title={LABEL}
                    loading={save.isPending}
                    onClick={saveNow}
                    // Above the link of the row.
                    className="relative z-10 shrink-0 text-muted-foreground"
                >
                    <CopyPlusIcon aria-hidden="true" />
                </Button>
            ) : (
                <Button
                    variant={look === "line" ? "outline" : "default"}
                    size={look === "line" ? "sm" : size}
                    loading={save.isPending}
                    onClick={saveNow}
                    className={cn(look === "line" && "shrink-0")}
                >
                    <CopyPlusIcon aria-hidden="true" />
                    {look === "line" ? "Save a copy" : LABEL}
                </Button>
            )}

            <Dialog open={isOpen} onOpenChange={setIsOpen}>
                <DialogContent>
                    {save.data && <Saved name={name} copy={save.data} />}
                    {needsLogin && <NeedsAccount name={name} />}
                    {save.error && !needsLogin && (
                        <NotSaved message={save.error.message} />
                    )}
                </DialogContent>
            </Dialog>
        </>
    );
}

function Saved({ name, copy }: { name: string; copy: SavedCopy }) {
    return (
        <>
            <DialogHeader>
                <DialogTitle className="wrap-anywhere">
                    Saved: {name}
                </DialogTitle>
                <DialogDescription>{ABOUT_THE_COPY}</DialogDescription>
            </DialogHeader>
            <LeftOut leftOut={copy.leftOut} />
            <DialogFooter>
                <DialogClose render={<Button variant="outline" />}>
                    Stay here
                </DialogClose>
                <OpenCopy copy={copy} />
            </DialogFooter>
        </>
    );
}

function NeedsAccount({ name }: { name: string }) {
    return (
        <>
            <DialogHeader>
                <DialogTitle>Where should we save it?</DialogTitle>
                <DialogDescription className="wrap-anywhere">
                    Create a free account or log in, and “{name}” is there. This
                    browser remembers it for you.
                </DialogDescription>
            </DialogHeader>
            <DialogFooter>
                <ButtonLink href="/login" variant="outline">
                    Log in
                </ButtonLink>
                <ButtonLink href="/signup">Create account</ButtonLink>
            </DialogFooter>
        </>
    );
}

function NotSaved({ message }: { message: string }) {
    return (
        <>
            <DialogHeader>
                <DialogTitle>We could not save it</DialogTitle>
            </DialogHeader>
            <Alert variant="error">{message}</Alert>
            <DialogFooter>
                <DialogClose render={<Button variant="outline" />}>
                    Close
                </DialogClose>
            </DialogFooter>
        </>
    );
}
