import { expect, test } from "vitest";
import { scaleFor } from "./use-note-pictures";

test("a photo of a phone gets small enough for the backend, and a small picture stays", () => {
    const photo = { width: 4032, height: 3024 };
    const scale = scaleFor(photo);

    expect(photo.width * scale * photo.height * scale).toBeLessThanOrEqual(
        4_194_304,
    );
    expect(scale).toBeLessThan(1);
    expect(scaleFor({ width: 300, height: 200 })).toBe(1);
});
