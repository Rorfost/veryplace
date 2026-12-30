import { cn } from "cn";
import type { Picture } from "./pictures";

/** One card for each thing. On a phone, two pictures stand next to each other. */
export const GALLERY_GRID =
    "grid grid-flow-dense grid-cols-2 gap-3 @4xl:grid-cols-3 @4xl:gap-4";

/** Everything without a picture needs the full width of a phone. */
export const galleryCard = (hasPicture: boolean) =>
    cn(
        "group relative flex min-w-0 flex-col overflow-hidden rounded-xl border bg-card",
        !hasPicture && "col-span-2 @4xl:col-span-1",
    );

type CardPictureProps = {
    picture: Picture;
    onOpen: () => void;
    /** The picture does not load. Then the thing is a normal card. */
    onMissing: () => void;
};

/** The picture on top of a card. The browser loads it when it comes near the screen. */
export function CardPicture({ picture, onOpen, onMissing }: CardPictureProps) {
    return (
        <button
            type="button"
            aria-label={`Show ${picture.name} large`}
            onClick={onOpen}
            className="block aspect-[4/3] w-full cursor-zoom-in overflow-hidden bg-muted outline-none focus-visible:outline-2 focus-visible:-outline-offset-4 focus-visible:outline-ring"
        >
            {/* eslint-disable-next-line @next/next/no-img-element -- It is a private picture, and already small. */}
            <img
                src={picture.address}
                alt=""
                loading="lazy"
                decoding="async"
                onError={onMissing}
                className="size-full object-cover transition-[scale] duration-500 ease-settle group-hover:scale-102 motion-reduce:transition-none"
            />
        </button>
    );
}
