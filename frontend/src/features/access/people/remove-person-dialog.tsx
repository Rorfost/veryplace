import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import {
    Dialog,
    DialogClose,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { countOf } from "@/lib/count-of";

type Choices = { deletesAdded: boolean; closesLink: boolean };

type RemovePersonDialogProps = {
    name: string;
    /** How many things this person added to the collection. */
    added: number;
    /** True when the thing has an open link. */
    hasLink: boolean;
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
    onRemove: (choices: Choices) => Promise<void>;
};

/** Asks only when there is something to choose: what the person added, and the link that still works. */
export function RemovePersonDialog({
    isOpen,
    onOpenChange,
    ...question
}: RemovePersonDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={onOpenChange}>
            <DialogContent className="max-w-lg">
                <Question {...question} onClose={() => onOpenChange(false)} />
            </DialogContent>
        </Dialog>
    );
}

type QuestionProps = Omit<
    RemovePersonDialogProps,
    "isOpen" | "onOpenChange"
> & { onClose: () => void };

/** Inside the window, so every new question starts without a choice. */
function Question({ name, added, hasLink, onRemove, onClose }: QuestionProps) {
    const [deletesAdded, setDeletesAdded] = useState(false);
    const [closesLink, setClosesLink] = useState(false);
    const [isWorking, setIsWorking] = useState(false);

    async function remove() {
        setIsWorking(true);
        await onRemove({ deletesAdded, closesLink });
        onClose();
    }

    return (
        <>
            <DialogHeader>
                <DialogTitle>Remove {name}?</DialogTitle>
                <DialogDescription>
                    {name} loses the access at once.
                    {added > 0 &&
                        " What this person added stays here, if you do not choose something else."}
                </DialogDescription>
            </DialogHeader>

            <div className="flex flex-col gap-1">
                {added > 0 && (
                    <Choice
                        isChosen={deletesAdded}
                        onChange={setDeletesAdded}
                        title={`Also delete the ${countOf(added, "thing")} that ${name} added`}
                        text="Your trash keeps them for 30 days."
                    />
                )}
                {hasLink && (
                    <Choice
                        isChosen={closesLink}
                        onChange={setClosesLink}
                        title="Also turn off the link"
                        text={`It works for everybody who has it, so ${name} can still use it.`}
                    />
                )}
            </div>

            <DialogFooter>
                <DialogClose
                    disabled={isWorking}
                    render={<Button variant="outline" />}
                >
                    Cancel
                </DialogClose>
                <Button
                    variant="destructive"
                    loading={isWorking}
                    onClick={remove}
                >
                    Remove {name}
                </Button>
            </DialogFooter>
        </>
    );
}

type ChoiceProps = {
    isChosen: boolean;
    onChange: (isChosen: boolean) => void;
    title: string;
    text: string;
};

function Choice({ isChosen, onChange, title, text }: ChoiceProps) {
    return (
        <label className="-mx-3 flex cursor-pointer items-start gap-3 rounded-lg px-3 py-2.5 hover:bg-accent">
            <Checkbox
                checked={isChosen}
                onCheckedChange={onChange}
                className="mt-0.5"
            />
            <span className="min-w-0">
                <span className="block font-medium wrap-anywhere">{title}</span>
                <span className="block text-sm text-pretty text-muted-foreground">
                    {text}
                </span>
            </span>
        </label>
    );
}
