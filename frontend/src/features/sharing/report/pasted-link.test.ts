import { expect, test } from "vitest";
import { readPastedLink } from "./pasted-link";

const { origin, host } = window.location;

test.each([
    [`${origin}/s/k7m2xq9r`, "/s/k7m2xq9r"],
    [`  ${origin}/s/raj/my-trip/ `, "/s/raj/my-trip"],
    [`${host}/s/raj/my-trip`, "/s/raj/my-trip"],
    ["/s/k7m2xq9r", "/s/k7m2xq9r"],
    [`${host}/u/raj_7`, "/u/raj_7"],
    // The same site without encryption is still our link.
    [`HTTP://${host}/s/k7m2xq9r`, "/s/k7m2xq9r"],
])("reads the link in %s", (pasted, link) => {
    expect(readPastedLink(pasted)).toBe(link);
});

test.each(["#the-key", "?from=chat", "?from=chat#the-key"])(
    "leaves out %s",
    (end) => {
        expect(readPastedLink(`${origin}/s/k7m2xq9r${end}`)).toBe(
            "/s/k7m2xq9r",
        );
    },
);

test.each([
    "",
    "k7m2xq9r",
    "https://example.com/s/k7m2xq9r",
    `https://example.com/${host}/s/k7m2xq9r`,
    `//example.com/s/k7m2xq9r`,
    `${origin}/links`,
    `${origin}/s/`,
    `${origin}/s/one/two/three`,
    "https://",
    "what is this?",
])("refuses %j", (pasted) => {
    expect(readPastedLink(pasted)).toBeNull();
});
