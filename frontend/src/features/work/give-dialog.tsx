import { useState } from "react";
import { CheckIcon } from "lucide-react";
import { cn } from "cn";
import { UserTile } from "@/components/user-tile";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toast";
import { countOf } from "@/lib/count-of";
import { type Candidate, useManageWork } from "./queries";

export const MAX_WORDS = 200;

type GiveDialogProps = {
    collectionId: string;
    people: Candidate[];
    placeIds: string[];
    /** Such as the name of one thing, or "3 things". */
    what: string;
    isOpen: boolean;
    onClose: () => void;
    onGiven?: () => void;
};

/** Gives something to a person in the list, with one sentence if it helps. */
export function GiveDialog({ isOpen, onClose, ...props }: GiveDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle className="wrap-anywhere">
                        Who does it?
                    </DialogTitle>
                    <DialogDescription className="wrap-anywhere">
                        For {props.what}. The person gets an email, and it stays
                        yours.
                    </DialogDescription>
                </DialogHeader>
                <GiveForm {...props} onClose={onClose} />
            </DialogContent>
        </Dialog>
    );
}

type GiveFormProps = Omit<GiveDialogProps, "isOpen">;

function GiveForm({
    collectionId,
    people,
    placeIds,
    onClose,
    onGiven,
}: GiveFormProps) {
    const { give } = useManageWork(collectionId);
    const [chosen, setChosen] = useState<Candidate>();
    const [note, setNote] = useState("");

    function send(event: React.FormEvent) {
        event.preventDefault();

        if (!chosen) {
            return;
        }

        give.mutate(
            {
                placeIds,
                personId: chosen.personId ?? undefined,
                note: note.trim() || undefined,
            },
            {
                onSuccess: () => {
                    toast.add({
                        type: "success",
                        title: `${countOf(placeIds.length, "thing")} for ${chosen.isMe ? "you" : chosen.person.name}`,
                    });
                    onGiven?.();
                    onClose();
                },
            },
        );
    }

    return (
        <form onSubmit={send} className="flex flex-col gap-5">
            {give.error && <Alert variant="error">{give.error.message}</Alert>}

            <div
                role="radiogroup"
                aria-label="Person"
                className="-mx-3 flex max-h-72 flex-col overflow-y-auto overscroll-contain"
            >
                {people.map((candidate) => {
                    const { personId, person, isMe } = candidate;
                    const isChosen = chosen === candidate;

                    return (
                        <button
                            key={personId ?? "owner"}
                            type="button"
                            role="radio"
                            aria-checked={isChosen}
                            onClick={() => setChosen(candidate)}
                            className={cn(
                                "flex min-h-12 cursor-pointer items-center gap-3 rounded-lg px-3 py-2 text-left hover:bg-muted focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring",
                                isChosen && "bg-soft hover:bg-soft",
                            )}
                        >
                            <UserTile
                                name={person.name}
                                photoUrl={person.photoUrl}
                                className="size-8 rounded-md text-sm"
                            />
                            <span className="min-w-0 flex-1 truncate font-medium">
                                {person.name}
                                {isMe && " (you)"}
                            </span>
                            {isChosen && (
                                <CheckIcon
                                    aria-hidden="true"
                                    className="size-5 shrink-0"
                                />
                            )}
                        </button>
                    );
                })}
            </div>

            {people.length < 2 && (
                <p className="text-sm text-pretty text-muted-foreground">
                    Invite people with “Share” first. Then you can give them
                    something here.
                </p>
            )}

            <Field>
                <FieldLabel>A short sentence (optional)</FieldLabel>
                <Input
                    dir="auto"
                    autoComplete="off"
                    maxLength={MAX_WORDS}
                    placeholder="The big one, please."
                    value={note}
                    onChange={({ target }) => setNote(target.value)}
                />
            </Field>

            <DialogFooter>
                <Button type="button" variant="outline" onClick={onClose}>
                    Cancel
                </Button>
                <Button
                    type="submit"
                    loading={give.isPending}
                    disabled={!chosen}
                >
                    Give
                </Button>
            </DialogFooter>
        </form>
    );
}
