import type { Metadata } from "next";
import circle from "@/features/collections/look/chat-covers/circle.png";
import falling from "@/features/collections/look/chat-covers/falling.png";
import fan from "@/features/collections/look/chat-covers/fan.png";
import leaf from "@/features/collections/look/chat-covers/leaf.png";
import row from "@/features/collections/look/chat-covers/row.png";
import waves from "@/features/collections/look/chat-covers/waves.png";
import type { CoverPattern } from "@/features/collections/look/cover-pattern";
import type { FoundItem } from "./find-shared-item";

/** A chat cannot draw a pattern, so each one is here as a picture too. */
const chatCovers: Record<CoverPattern, { src: string }> = {
    FAN: fan,
    FALLING: falling,
    ROW: row,
    CIRCLE: circle,
    WAVES: waves,
    LEAF: leaf,
};

const DESCRIPTION = "Someone shared this with VeryPlace.";

const nothingAboutTheItem: Metadata = {
    title: "Shared link",
    description: DESCRIPTION,
    robots: { index: false },
};

/**
 * What a chat app shows when somebody sends the link. The backend decides what everybody may know:
 * the name and the cover of a collection that opens at once, and nothing about everything else.
 */
export function describePreview(item: FoundItem): Metadata {
    const preview = "problem" in item ? null : item.preview;

    if (!preview) {
        return nothingAboutTheItem;
    }

    const { name, coverPattern, coverAddress } = preview;
    const cover =
        coverAddress ??
        (coverPattern && chatCovers[coverPattern as CoverPattern]?.src) ??
        "/opengraph-image.png";

    return {
        ...nothingAboutTheItem,
        title: name,
        openGraph: {
            siteName: "VeryPlace",
            type: "website",
            title: name,
            description: DESCRIPTION,
            images: [{ url: cover, alt: "" }],
        },
        twitter: { card: "summary_large_image", images: [cover] },
    };
}
