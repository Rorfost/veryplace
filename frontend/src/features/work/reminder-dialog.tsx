import { useState } from "react";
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
import { toLocalInput } from "@/lib/local-input";
import { useChangeMyWork } from "./queries";

type ReminderDialogProps = {
    workId: string;
    remindAt: string | null;
    isOpen: boolean;
    onClose: () => void;
};

/** An own reminder for something that somebody has to do. */
export function ReminderDialog({
    workId,
    remindAt,
    isOpen,
    onClose,
}: ReminderDialogProps) {
    const { remind } = useChangeMyWork();
    const [time, setTime] = useState(remindAt ? toLocalInput(remindAt) : "");

    const save = (remindAt?: string) =>
        remind.mutate(
            { workId, remindAt },
            {
                onSuccess: () => {
                    toast.add({
                        type: "success",
                        title: remindAt ? "Reminder is set" : "No reminder",
                    });
                    onClose();
                },
            },
        );

    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>Remind me</DialogTitle>
                    <DialogDescription>
                        You get an email. Nobody else sees your reminder.
                    </DialogDescription>
                </DialogHeader>
                <form
                    onSubmit={(event) => {
                        event.preventDefault();

                        if (time) {
                            save(new Date(time).toISOString());
                        }
                    }}
                    className="flex flex-col gap-5"
                >
                    {remind.error && (
                        <Alert variant="error">{remind.error.message}</Alert>
                    )}
                    <Field>
                        <FieldLabel>Day and time</FieldLabel>
                        <Input
                            autoFocus
                            type="datetime-local"
                            value={time}
                            onChange={({ target }) => setTime(target.value)}
                            className="max-w-xs"
                        />
                    </Field>
                    <DialogFooter>
                        {remindAt && (
                            <Button
                                type="button"
                                variant="outline"
                                disabled={remind.isPending}
                                onClick={() => save()}
                            >
                                No reminder
                            </Button>
                        )}
                        <Button
                            type="submit"
                            loading={remind.isPending}
                            disabled={time === ""}
                        >
                            Set reminder
                        </Button>
                    </DialogFooter>
                </form>
            </DialogContent>
        </Dialog>
    );
}
