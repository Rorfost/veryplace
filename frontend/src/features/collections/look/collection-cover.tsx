"use client";

import { useState } from "react";
import {
    type CoverPattern,
    coverPatterns,
    CoverDrawing,
} from "./cover-pattern";

type CollectionCoverProps = {
    pattern: CoverPattern | null;
    /** Where the own picture of the owner is. */
    pictureUrl: string | null;
    /** Something that never changes, such as the address of the collection. */
    seed: string;
};

/**
 * The cover in a grid, where every collection needs a picture. One without a cover gets one of our
 * drawings, and always the same one.
 */
export function CollectionCover({
    pattern,
    pictureUrl,
    seed,
}: CollectionCoverProps) {
    const [missing, setMissing] = useState<string>();

    if (!pictureUrl || pictureUrl === missing) {
        return <CoverDrawing pattern={pattern ?? drawingFor(seed)} />;
    }

    return (
        // eslint-disable-next-line @next/next/no-img-element -- Our API already makes it small.
        <img
            src={pictureUrl}
            alt=""
            loading="lazy"
            decoding="async"
            onError={() => setMissing(pictureUrl)}
            className="size-full object-cover"
        />
    );
}

function drawingFor(seed: string) {
    const sum = [...seed].reduce(
        (sum, letter) => (sum * 31 + letter.charCodeAt(0)) % 9973,
        0,
    );

    return coverPatterns[sum % coverPatterns.length].value;
}
