import { useState } from "react";
import { Alert, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogClose,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { toast } from "@/components/ui/toast";
import type { Area } from "@/lib/picture";
import { useSavePhoto } from "../mutations";
import { CropArea } from "./crop-area";
import { cutOut } from "./picture";

type PhotoDialogProps = {
    /** The address of the picture that the user has chosen. */
    picture?: string;
    open: boolean;
    onOpenChange: (open: boolean) => void;
    /** The dialog is gone, so nobody needs the picture any more. */
    onClosed: () => void;
    /** Where the keyboard continues after the dialog. */
    finalFocus: React.RefObject<HTMLElement | null>;
};

/** The user chooses which part of a picture other parts of VeryPlace show, and saves it. */
export function PhotoDialog({
    picture,
    open,
    onOpenChange,
    onClosed,
    finalFocus,
}: PhotoDialogProps) {
    const [area, setArea] = useState<Area>();
    const save = useSavePhoto();

    function handleOpenChange(nextOpen: boolean) {
        // The photo is already on its way, so the user should see how it ends.
        if (!save.isPending) {
            save.reset();
            onOpenChange(nextOpen);
        }
    }

    function savePhoto() {
        if (!picture || !area) {
            return;
        }

        save.mutate(cutOut(picture, area), {
            onSuccess: () => {
                toast.add({ type: "success", title: "Photo saved" });
                onOpenChange(false);
            },
        });
    }

    return (
        <Dialog
            open={open}
            onOpenChange={handleOpenChange}
            onOpenChangeComplete={(isOpen) => !isOpen && onClosed()}
        >
            <DialogContent
                showCloseButton={!save.isPending}
                finalFocus={finalFocus}
            >
                <DialogHeader>
                    <DialogTitle>Adjust your photo</DialogTitle>
                    <DialogDescription>
                        Drag it until the right part is inside the square.
                    </DialogDescription>
                </DialogHeader>

                {save.error && (
                    <Alert variant="error">
                        <AlertTitle>{save.error.message}</AlertTitle>
                    </Alert>
                )}

                {picture && <CropArea picture={picture} onChange={setArea} />}

                <DialogFooter>
                    <DialogClose
                        disabled={save.isPending}
                        render={<Button variant="outline" />}
                    >
                        Cancel
                    </DialogClose>
                    <Button loading={save.isPending} onClick={savePhoto}>
                        Save photo
                    </Button>
                </DialogFooter>
            </DialogContent>
        </Dialog>
    );
}
