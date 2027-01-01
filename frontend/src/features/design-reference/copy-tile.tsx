"use client";

import { cn } from "cn";
import { copyText } from "@/lib/copy-text";

type CopyTileProps = React.ComponentProps<"button"> & {
    /** What people can paste after the click. */
    text: string;
};

/** Anything on the design page that a click copies. */
export function CopyTile({ text, className, ...props }: CopyTileProps) {
    return (
        <button
            type="button"
            title={`Copy ${text}`}
            onClick={() => copyText(text)}
            className={cn(
                "cursor-pointer rounded-md text-left transition-colors duration-150 hover:bg-muted focus-visible:outline-2 focus-visible:outline-ring motion-reduce:transition-none",
                className,
            )}
            {...props}
        />
    );
}
