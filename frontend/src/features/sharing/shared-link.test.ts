import { expect, test } from "vitest";
import { readSharedLink } from "./shared-link";

test("reads a link with a code and a link with a name", () => {
    expect(readSharedLink("/s/k7m2xq9r")).toEqual({ code: "k7m2xq9r" });
    expect(readSharedLink("/s/raj_1/My-Trip")).toEqual({
        username: "raj_1",
        name: "My-Trip",
    });
});

test.each([
    "/s",
    "/s/",
    "/s/raj/",
    "/s/raj/my-trip/more",
    "/s/a%00b",
    "/s/../login",
    `/s/${"a".repeat(51)}`,
    "/settings",
])("%s is not a link to something shared", (pathname) => {
    expect(readSharedLink(pathname)).toBeNull();
});
