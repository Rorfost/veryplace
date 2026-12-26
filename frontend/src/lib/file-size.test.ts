import { expect, test } from "vitest";
import { fileSize } from "./file-size";

const KB = 1024;
const MB = KB * KB;

test.each([
    [1, "1 KB"],
    [KB, "1 KB"],
    [840 * KB, "840 KB"],
    [1023.4 * KB, "1023 KB"],
    [MB - 1, "1 MB"],
    [MB, "1 MB"],
    [1.24 * MB, "1.2 MB"],
    [20 * MB - 1, "20 MB"],
    [20 * MB, "20 MB"],
])("%d bytes are %s", (bytes, text) => {
    expect(fileSize(bytes)).toBe(text);
});
