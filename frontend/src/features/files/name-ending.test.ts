import { expect, test } from "vitest";
import { endingOf } from "./name-ending";

test.each([
    ["goa.jpg", ".jpg"],
    ["Goa.JPG", ".jpg"],
    ["backup.tar.gz", ".gz"],
    ["यात्रा.pdf", ".pdf"],
    ["README", undefined],
    [".env", undefined],
    ["Dr. Rao", undefined],
    ["goa.", undefined],
])("%s ends with %s", (name, ending) => {
    expect(endingOf(name)).toBe(ending);
});
