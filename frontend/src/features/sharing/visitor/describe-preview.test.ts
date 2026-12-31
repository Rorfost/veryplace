import { expect, test, vi } from "vitest";
import { describePreview } from "./describe-preview";
import type { FoundItem } from "./find-shared-item";

// Only Next.js turns a picture into an object with an address.
vi.mock("@/features/collections/look/chat-covers/waves.png", () => ({
    default: { src: "/waves.png" },
}));

const collection = {
    kind: "COLLECTION",
    needsPassword: false,
    hasOpenLimit: false,
    collects: false,
    website: null,
    targetUrl: null,
    opensAt: null,
    file: null,
    preview: {
        name: "Trip to Goa",
        coverPattern: null,
        coverAddress: null,
    },
} satisfies FoundItem;

const pictureOf = (item: FoundItem) =>
    JSON.stringify(describePreview(item).openGraph?.images);

test("a chat shows the name and the cover", () => {
    const { preview } = collection;
    const address = "/api/v1/shared-covers/p1";

    expect(describePreview(collection).title).toBe("Trip to Goa");
    expect(pictureOf(collection)).toContain("/opengraph-image.png");
    expect(
        pictureOf({
            ...collection,
            preview: { ...preview, coverPattern: "WAVES" },
        }),
    ).toContain("/waves.png");
    expect(
        pictureOf({
            ...collection,
            preview: { ...preview, coverAddress: address },
        }),
    ).toContain(address);
});

test("a chat learns nothing about a protected or a missing item", () => {
    for (const item of [
        { ...collection, needsPassword: true, preview: null },
        { problem: "SHARED_ITEM_NOT_FOUND" },
    ] satisfies FoundItem[]) {
        const preview = describePreview(item);

        expect(preview.title).toBe("Shared link");
        expect(preview.openGraph).toBeUndefined();
        expect(preview.robots).toEqual({ index: false });
    }
});
