"use client";

import { useState } from "react";
import { cn } from "cn";

type UserTileProps = {
    name: string;
    /** Without it, the tile shows the first letter of the name. */
    photoUrl?: string | null;
    className?: string;
    /** For an animation. It plays again when the letter changes. */
    letterClassName?: string;
};

/** A small tile with the photo of a user. The name is always next to it, so it needs no text. */
export function UserTile({
    name,
    photoUrl,
    className,
    letterClassName,
}: UserTileProps) {
    const [brokenUrl, setBrokenUrl] = useState<string>();

    // Finds letters as people see them. An emoji can be many characters for JavaScript.
    const [firstLetter] = new Intl.Segmenter().segment(name.toUpperCase());

    /** The photo from the server can fail before React is ready to hear about it. */
    function checkPhoto(photo: HTMLImageElement | null) {
        if (photo?.complete && photo.naturalWidth === 0) {
            setBrokenUrl(photoUrl ?? undefined);
        }
    }

    return (
        <span
            aria-hidden="true"
            className={cn(
                "grid size-9 shrink-0 place-items-center overflow-hidden rounded-full bg-soft font-display text-base font-bold text-soft-foreground",
                className,
            )}
        >
            {photoUrl && photoUrl !== brokenUrl ? (
                // eslint-disable-next-line @next/next/no-img-element -- Our API already makes it small.
                <img
                    key={photoUrl}
                    ref={checkPhoto}
                    src={photoUrl}
                    alt=""
                    onError={() => setBrokenUrl(photoUrl)}
                    className="size-full object-cover"
                />
            ) : (
                <span key={firstLetter?.segment} className={letterClassName}>
                    {firstLetter?.segment}
                </span>
            )}
        </span>
    );
}
