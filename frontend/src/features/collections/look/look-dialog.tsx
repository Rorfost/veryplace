import { useId, useRef } from "react";
import { Radio } from "@base-ui/react/radio";
import { RadioGroup } from "@base-ui/react/radio-group";
import { ImageUpIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { useChangeCollection } from "../mutations";
import type { Collection } from "../queries";
import {
    CoverDrawing,
    type CoverPattern,
    coverPatterns,
} from "./cover-pattern";
import { useOwnCover } from "./use-own-cover";

const looks = [
    {
        value: "LIST",
        label: "List",
        description: "Best for texts and tasks",
    },
    {
        value: "GALLERY",
        label: "Gallery",
        description: "Shows pictures large",
    },
] as const;

type LookDialogProps = {
    collection: Collection;
    isOpen: boolean;
    onClose: () => void;
};

/** The owner chooses a cover and the look. Every choice counts at once, for everybody. */
export function LookDialog({ collection, isOpen, onClose }: LookDialogProps) {
    const { id, look, cover } = collection;
    const change = useChangeCollection(id);
    const ownCover = useOwnCover(id);
    const picker = useRef<HTMLInputElement>(null);
    const lookId = useId();
    const coverId = useId();

    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="max-w-xl">
                <DialogHeader>
                    <DialogTitle>Cover and look</DialogTitle>
                    <DialogDescription>
                        Everybody who opens this collection sees it like this.
                    </DialogDescription>
                </DialogHeader>

                <section className="flex flex-col gap-3">
                    <h3 id={coverId} className="font-semibold">
                        Cover
                    </h3>

                    <RadioGroup
                        aria-labelledby={coverId}
                        value={cover?.pattern ?? null}
                        onValueChange={(coverPattern: CoverPattern | null) =>
                            change.mutate(
                                { coverPattern },
                                { onError: showProblem },
                            )
                        }
                        className="grid grid-cols-2 gap-3 sm:grid-cols-3"
                    >
                        {coverPatterns.map(({ value, label }) => (
                            <Radio.Root
                                key={value}
                                value={value}
                                aria-label={label}
                                title={label}
                                className="aspect-[2/1] cursor-pointer overflow-hidden rounded-lg outline-offset-3 focus-visible:outline-2 focus-visible:outline-ring data-checked:ring-3 data-checked:ring-primary data-checked:ring-offset-3 data-checked:ring-offset-popover"
                            >
                                <CoverDrawing pattern={value} />
                            </Radio.Root>
                        ))}
                    </RadioGroup>

                    <div className="flex flex-wrap gap-3">
                        <Button
                            variant="outline"
                            loading={ownCover.isPending}
                            onClick={() => picker.current?.click()}
                        >
                            <ImageUpIcon aria-hidden="true" />
                            {cover?.pictureAddress
                                ? "Choose another picture"
                                : "Use my own picture"}
                        </Button>
                        {cover && (
                            <Button
                                variant="ghost"
                                onClick={() =>
                                    change.mutate(
                                        { coverPattern: null },
                                        { onError: showProblem },
                                    )
                                }
                            >
                                Remove cover
                            </Button>
                        )}
                        <input
                            ref={picker}
                            type="file"
                            accept="image/*"
                            hidden
                            aria-label="Choose a picture for the cover"
                            onChange={(event) => {
                                const [file] = event.target.files ?? [];
                                // The same picture must work a second time.
                                event.target.value = "";

                                if (file) {
                                    ownCover.mutate(file, {
                                        onError: showProblem,
                                    });
                                }
                            }}
                        />
                    </div>
                    <p className="text-sm text-pretty text-muted-foreground">
                        A chat shows the name and the cover when you send the
                        link. With a password or a limit, it shows only
                        VeryPlace.
                    </p>
                </section>

                <section className="flex flex-col gap-3">
                    <h3 id={lookId} className="font-semibold">
                        Look
                    </h3>
                    <ChoiceGroup
                        aria-label="Look"
                        options={looks}
                        value={
                            change.isPending && change.variables.look
                                ? change.variables.look
                                : look
                        }
                        onValueChange={(look) =>
                            change.mutate({ look }, { onError: showProblem })
                        }
                        className="grid grid-cols-2"
                    />
                </section>
            </DialogContent>
        </Dialog>
    );
}
