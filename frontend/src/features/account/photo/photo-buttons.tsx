import { useRef, useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { toast } from "@/components/ui/toast";
import { api } from "@/lib/api-client";
import { useRemovePhoto } from "../mutations";
import { useAccount } from "../session/login-watcher";
import { PhotoDialog } from "./photo-dialog";
import { preparePicture } from "./picture";

type PhotoButtonsProps = {
    /** The ID of the file input, so a label somewhere else can open it too. */
    inputId: string;
};

/** Adds, changes and removes the photo of the user. */
export function PhotoButtons({ inputId }: PhotoButtonsProps) {
    const { photoUrl, hasGooglePhoto } = useAccount();
    const input = useRef<HTMLInputElement>(null);
    const chooseButton = useRef<HTMLButtonElement>(null);

    const [picture, setPicture] = useState<string>();
    const [isAdjusting, setIsAdjusting] = useState(false);
    const remove = useRemovePhoto();

    const open = useMutation<string, Error, File | "Google photo">({
        mutationFn: async (source) =>
            preparePicture(
                source === "Google photo"
                    ? await api.getFile("/accounts/me/google-photo")
                    : source,
            ),
        onSuccess: (address) => {
            setPicture(address);
            setIsAdjusting(true);
        },
    });

    function openChosen({ target }: React.ChangeEvent<HTMLInputElement>) {
        const file = target.files?.[0];

        if (file) {
            open.mutate(file);
        }

        // Otherwise the browser says nothing when the user chooses the same picture again.
        target.value = "";
    }

    function forgetPicture() {
        if (picture) {
            URL.revokeObjectURL(picture);
            setPicture(undefined);
        }
    }

    async function removePhoto() {
        await remove.mutateAsync();
        toast.add({ type: "success", title: "Photo removed" });
        // The button that was pressed is gone, so the focus needs a new place.
        chooseButton.current?.focus();
    }

    const isOpening = (source: "Google photo" | "a file") =>
        open.isPending &&
        (open.variables === "Google photo") === (source === "Google photo");

    return (
        <div className="flex flex-col gap-3">
            <input
                ref={input}
                id={inputId}
                type="file"
                accept="image/*"
                hidden
                aria-label="Your photo"
                disabled={open.isPending}
                onChange={openChosen}
            />

            <div className="flex flex-wrap gap-3">
                <Button
                    ref={chooseButton}
                    variant="outline"
                    size="sm"
                    loading={isOpening("a file")}
                    disabled={open.isPending}
                    onClick={() => input.current?.click()}
                >
                    {photoUrl ? "Change photo" : "Add a photo"}
                </Button>

                {hasGooglePhoto && (
                    <Button
                        variant="outline"
                        size="sm"
                        loading={isOpening("Google photo")}
                        disabled={open.isPending}
                        onClick={() => open.mutate("Google photo")}
                    >
                        Use my Google photo
                    </Button>
                )}

                {photoUrl && (
                    <ConfirmDialog
                        trigger={
                            <Button variant="ghost" size="sm">
                                Remove
                            </Button>
                        }
                        title="Remove your photo?"
                        description="The first letter of your name takes its place. You can add a photo again at any time."
                        confirmLabel="Remove photo"
                        destructive
                        onConfirm={removePhoto}
                    />
                )}
            </div>

            {open.error && (
                <p role="alert" className="text-sm text-pretty text-error">
                    {open.error.message}
                </p>
            )}

            <PhotoDialog
                picture={picture}
                open={isAdjusting}
                onOpenChange={setIsAdjusting}
                onClosed={forgetPicture}
                finalFocus={chooseButton}
            />
        </div>
    );
}
