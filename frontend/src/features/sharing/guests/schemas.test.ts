import { expect, test } from "vitest";
import {
    guestShareSchema,
    nothingToShare,
    recognizeKind,
    toKind,
    toLabel,
} from "./schemas";

test.each([
    "example.com",
    " example.com/a?b=c#d \n",
    "https://example.com/a very",
    "HTTP://localhost:3000/x",
    "sub.example.co.uk:8080/path",
    "पर्यटन.भारत/गोवा",
])("%j may be an address", (typed) => {
    const isOneWord = !typed.trim().includes(" ");

    expect(recognizeKind(typed)).toBe(isOneWord ? "LINK" : "PLAIN");
});

test.each([
    "",
    "hello",
    "Look at example.com",
    "asha@example.com",
    "3.50",
    "e.g.",
    "Bye.",
    "example.com\nsecond line",
])("%j is a text", (typed) => {
    expect(recognizeKind(typed)).toBe("PLAIN");
});

test("the choice of the visitor counts more", () => {
    const content = "example.com";

    expect(toKind({ content, chosenKind: null })).toBe("LINK");
    expect(toKind({ content, chosenKind: "CODE" })).toBe("CODE");
});

test("the label is the address without https://, or the first line of a text", () => {
    const label = (content: string) => toLabel({ ...nothingToShare, content });

    expect(label("https://example.com/")).toBe("example.com");
    expect(label("\n  Wifi  \nGoa-Beach")).toBe("Wifi");
    expect(label("a".repeat(150))).toBe(`${"a".repeat(100)}…`);
});

test("only a text has a longest length here, because the backend checks an address", () => {
    const messageFor = (content: string) =>
        guestShareSchema.safeParse({ ...nothingToShare, content }).error
            ?.issues[0].message;

    expect(messageFor("a".repeat(10_000))).toBeUndefined();
    expect(messageFor("a".repeat(10_001))).toBe(
        "Without an account, a text can have 10,000 characters. Yours has 10,001.",
    );
    expect(messageFor(`example.com/${"a".repeat(10_001)}`)).toBeUndefined();
    expect(messageFor(" \n ")).toBe("Paste a link or write a text.");
});
