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
import { Field, FieldDescription, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { useManageWork, type WorkPlace } from "./queries";

const MAX_PLACES = 50;

type PlaceDialogProps = {
    collectionId: string;
    place: WorkPlace;
    /** A task has its own date. */
    isTask: boolean;
    isOpen: boolean;
    onClose: () => void;
};

/** How many people one thing needs, and until when. */
export function PlaceDialog({ isOpen, onClose, ...props }: PlaceDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>Places and day</DialogTitle>
                </DialogHeader>
                <PlaceForm {...props} onClose={onClose} />
            </DialogContent>
        </Dialog>
    );
}

type PlaceFormProps = Omit<PlaceDialogProps, "isOpen">;

function PlaceForm({ collectionId, place, isTask, onClose }: PlaceFormProps) {
    const { changePlace } = useManageWork(collectionId);
    const [places, setPlaces] = useState(String(place.places));
    const [untilDay, setUntilDay] = useState(
        isTask ? "" : (place.untilDay ?? ""),
    );

    function save(event: React.FormEvent) {
        event.preventDefault();
        changePlace.mutate(
            {
                placeId: place.placeId,
                places: Math.min(Math.max(Number(places) || 1, 1), MAX_PLACES),
                untilDay: untilDay || undefined,
            },
            { onSuccess: onClose },
        );
    }

    return (
        <form onSubmit={save} className="flex flex-col gap-5">
            {changePlace.error && (
                <Alert variant="error">{changePlace.error.message}</Alert>
            )}

            <Field>
                <FieldLabel>How many people can take it?</FieldLabel>
                <Input
                    autoFocus
                    type="number"
                    inputMode="numeric"
                    min={1}
                    max={MAX_PLACES}
                    value={places}
                    onChange={({ target }) => setPlaces(target.value)}
                    className="max-w-28"
                />
            </Field>

            {isTask ? (
                <p className="text-sm text-muted-foreground">
                    The day is the date of the task.
                </p>
            ) : (
                <Field>
                    <FieldLabel>Until (optional)</FieldLabel>
                    <Input
                        type="date"
                        value={untilDay}
                        onChange={({ target }) => setUntilDay(target.value)}
                        className="max-w-48"
                    />
                    <FieldDescription>
                        After this day, it says “late” until it is done.
                    </FieldDescription>
                </Field>
            )}

            <DialogFooter>
                <Button type="button" variant="outline" onClick={onClose}>
                    Cancel
                </Button>
                <Button type="submit" loading={changePlace.isPending}>
                    Save
                </Button>
            </DialogFooter>
        </form>
    );
}
