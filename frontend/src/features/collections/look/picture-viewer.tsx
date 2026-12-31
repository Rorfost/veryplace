import { cn } from "cn";
import { ChevronLeftIcon, ChevronRightIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTitle } from "@/components/ui/dialog";
import type { Picture } from "./pictures";

type PictureViewerProps = {
    pictures: Picture[];
    /** The picture that is open. Without one, the window is closed. */
    openId: string | undefined;
    onChange: (openId: string | undefined) => void;
    /** What somebody can do with it, such as a download. */
    renderAction?: (id: string) => React.ReactNode;
};

/** One picture in large. The arrows lead to the others, also the ones on the keyboard. */
export function PictureViewer({
    pictures,
    openId,
    onChange,
    renderAction,
}: PictureViewerProps) {
    const index = pictures.findIndex(({ id }) => id === openId);
    const picture = pictures[index];

    function moveBy(steps: number) {
        const next = pictures[index + steps];

        if (next) {
            onChange(next.id);
        }
    }

    return (
        <Dialog
            open={picture !== undefined}
            onOpenChange={(open) => !open && onChange(undefined)}
        >
            {picture && (
                <DialogContent
                    className="max-w-3xl gap-4 p-4 sm:p-5"
                    onKeyDown={({ key }) => {
                        if (key === "ArrowLeft") {
                            moveBy(-1);
                        } else if (key === "ArrowRight") {
                            moveBy(1);
                        }
                    }}
                >
                    <DialogTitle className="truncate py-1.5 pr-12 text-lg">
                        <span dir="auto">{picture.name}</span>
                    </DialogTitle>

                    {/* The small copy, because the large picture would use a lot of traffic. */}
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img
                        key={picture.id}
                        src={picture.address}
                        alt={picture.name}
                        className="h-[60dvh] w-full rounded-lg bg-muted object-contain"
                    />

                    <div className="flex flex-wrap items-center gap-2">
                        <ArrowButton
                            label="Previous picture"
                            isOff={index === 0}
                            onClick={() => moveBy(-1)}
                        >
                            <ChevronLeftIcon aria-hidden="true" />
                        </ArrowButton>
                        <ArrowButton
                            label="Next picture"
                            isOff={index === pictures.length - 1}
                            onClick={() => moveBy(1)}
                        >
                            <ChevronRightIcon aria-hidden="true" />
                        </ArrowButton>
                        <p
                            aria-live="polite"
                            className="text-muted-foreground tabular-nums"
                        >
                            {index + 1} of {pictures.length}
                        </p>
                        <div className="ml-auto">
                            {renderAction?.(picture.id)}
                        </div>
                    </div>
                </DialogContent>
            )}
        </Dialog>
    );
}

type ArrowButtonProps = {
    label: string;
    isOff: boolean;
    onClick: () => void;
    children: React.ReactNode;
};

/** It keeps the focus at the end, so the arrow keys still work. */
const ArrowButton = ({ label, isOff, ...props }: ArrowButtonProps) => (
    <Button
        variant="outline"
        size="icon"
        aria-label={label}
        aria-disabled={isOff}
        className={cn(isOff && "opacity-40")}
        {...props}
    />
);
