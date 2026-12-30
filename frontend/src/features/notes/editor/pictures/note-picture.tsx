"use client";

import { useState } from "react";
import type { NoteContent } from "../note-content";
import { widthOnThePage } from "./picture-size";

type NotePictureProps = {
    block: NoteContent;
    /** The picture ID comes behind it. */
    picturesAddress: string;
};

/** A picture for somebody who reads the note. */
export function NotePicture({ block, picturesAddress }: NotePictureProps) {
    const { pictureId, width, height, alt } = block.attrs ?? {};
    const [isMissing, setIsMissing] = useState(false);

    if (isMissing) {
        return (
            <figure data-missing="true">
                {alt || "We cannot show this picture now."}
            </figure>
        );
    }

    return (
        <figure>
            {/* Next.js cannot make a private picture smaller. The writer's browser did it before. */}
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
                src={picturesAddress + encodeURIComponent(pictureId)}
                alt={alt ?? ""}
                width={width}
                height={height}
                style={{ width: widthOnThePage({ width, height }) }}
                loading="lazy"
                decoding="async"
                onError={() => setIsMissing(true)}
            />
        </figure>
    );
}

/** For somebody with an account. Visitors get another address from the backend. */
export const picturesAddressOf = (noteId: string) =>
    `/api/v1/notes/${noteId}/pictures/`;
