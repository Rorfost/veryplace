import { useState } from "react";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { MAX_WORDS } from "./give-dialog";
import { useManageWork, type Worker } from "./queries";
import { nameOfWorker } from "./work-words";

type NotFinishedDialogProps = {
    collectionId: string;
    /** Undefined while the window is closed. */
    worker: Worker | undefined;
    onClose: () => void;
};

/** One sentence that says what is missing. Then the thing goes back to the person. */
export function NotFinishedDialog({
    collectionId,
    worker,
    onClose,
}: NotFinishedDialogProps) {
    const { change } = useManageWork(collectionId);
    const [answer, setAnswer] = useState("");

    function send(event: React.FormEvent) {
        event.preventDefault();

        if (worker) {
            change.mutate(
                {
                    workId: worker.id,
                    isDone: false,
                    answer: answer.trim() || undefined,
                },
                {
                    onSuccess: () => {
                        setAnswer("");
                        onClose();
                    },
                },
            );
        }
    }

    return (
        <Dialog
            open={worker !== undefined}
            onOpenChange={(open) => !open && onClose()}
        >
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>What is missing?</DialogTitle>
                </DialogHeader>
                <form onSubmit={send} className="flex flex-col gap-5">
                    {change.error && (
                        <Alert variant="error">{change.error.message}</Alert>
                    )}
                    <Field>
                        <FieldLabel>
                            One sentence for{" "}
                            {worker ? nameOfWorker(worker) : ""}
                        </FieldLabel>
                        <Input
                            autoFocus
                            dir="auto"
                            autoComplete="off"
                            maxLength={MAX_WORDS}
                            placeholder="The prices are still missing."
                            value={answer}
                            onChange={({ target }) => setAnswer(target.value)}
                        />
                    </Field>
                    <DialogFooter>
                        <Button
                            type="button"
                            variant="outline"
                            onClick={onClose}
                        >
                            Cancel
                        </Button>
                        <Button type="submit" loading={change.isPending}>
                            Give it back
                        </Button>
                    </DialogFooter>
                </form>
            </DialogContent>
        </Dialog>
    );
}
