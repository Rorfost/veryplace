import { useState } from "react";
import type { Collection } from "../queries";
import { CoverDrawing } from "./cover-pattern";

/** The picture on top of a collection. Nothing stands here when it has none. */
export function Cover({ cover }: { cover: Collection["cover"] }) {
    const [missing, setMissing] = useState<string>();
    const picture = cover?.pictureAddress;

    if (!cover || (picture && picture === missing)) {
        return null;
    }

    return (
        <div
            data-testid="cover"
            className="aspect-[2/1] overflow-hidden rounded-xl bg-muted sm:aspect-[7/2]"
        >
            {cover.pattern ? (
                <CoverDrawing pattern={cover.pattern} />
            ) : (
                // Next.js cannot make a private picture smaller. The browser of the owner did it before.
                // eslint-disable-next-line @next/next/no-img-element
                <img
                    src={picture!}
                    alt=""
                    decoding="async"
                    onError={() => setMissing(picture!)}
                    className="size-full object-cover"
                />
            )}
        </div>
    );
}
