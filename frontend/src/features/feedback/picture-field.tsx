import { useRef } from "react";
import { cn } from "cn";
import { ImagePlusIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useFileDrop } from "@/lib/use-file-drop";
import type { Picture } from "./use-picture";

/** Adds one picture. The user can also drop it anywhere, or paste it into the dialog. */
export function PictureField({ picture }: { picture: Picture }) {
    const input = useRef<HTMLInputElement>(null);
    const chooseButton = useRef<HTMLButtonElement>(null);

    const isOver = useFileDrop(({ files }) => picture.choose(files[0]), {
        comesFirst: true,
    });

    function takeChosen({ target }: React.ChangeEvent<HTMLInputElement>) {
        picture.choose(target.files?.[0]);

        // Otherwise the browser says nothing when the user chooses the same picture again.
        target.value = "";
    }

    function remove() {
        picture.remove();
        // The button that was pressed is gone, so the focus needs a new place.
        chooseButton.current?.focus();
    }

    return (
        <div
            className={cn(
                "flex flex-col items-start gap-3 rounded-lg outline-offset-8",
                isOver && "outline-2 outline-primary outline-dashed",
            )}
        >
            {picture.address && (
                // eslint-disable-next-line @next/next/no-img-element -- It is only in this browser.
                <img
                    src={picture.address}
                    alt="Your picture"
                    // A long picture would be a thin line, so it shows only its top.
                    className="max-h-40 max-w-full min-w-24 rounded-lg border object-cover object-top"
                />
            )}

            <input
                ref={input}
                type="file"
                accept="image/*"
                hidden
                aria-label="Picture"
                onChange={takeChosen}
            />

            <div className="flex flex-wrap items-center gap-3">
                <Button
                    ref={chooseButton}
                    variant="outline"
                    size="sm"
                    loading={picture.isPreparing}
                    onClick={() => input.current?.click()}
                >
                    <ImagePlusIcon aria-hidden="true" />
                    {picture.address ? "Change picture" : "Add a picture"}
                </Button>

                {picture.address ? (
                    <Button variant="ghost" size="sm" onClick={remove}>
                        Remove
                    </Button>
                ) : (
                    // Nobody can drag a picture with a finger.
                    <span className="text-sm text-muted-foreground pointer-coarse:hidden">
                        {isOver
                            ? "Drop it to add it"
                            : "You can also drop or paste it here."}
                    </span>
                )}
            </div>

            {picture.error && (
                <p role="alert" className="text-sm text-pretty text-error">
                    {picture.error.message}
                </p>
            )}
        </div>
    );
}
