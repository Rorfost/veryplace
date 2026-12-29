import { expect, test } from "vitest";
import { readInput } from "./read-input";

const kindOf = (text: string) => readInput(text).kind;

test.each([
    "https://example.com",
    "http://localhost.example:3000/a?b=c#d",
    "www.example.com",
    "example.com/trip",
    "müller.example",
    " example.com ",
    // With a scheme, the ending does not matter.
    "https://example.com/report.pdf",
])("%s is a website", (text) => expect(kindOf(text)).toBe("websites"));

test("finds several websites, each only once", () => {
    expect(readInput("a.example\n\nb.example/x\r\na.example")).toEqual({
        kind: "websites",
        addresses: ["a.example", "b.example/x"],
    });
});

test.each([
    "Call the electrician",
    "report.pdf",
    "Look at example.com",
    "example.com\nis nice",
    "asha@example.com",
    "COVID-19",
    "iPhone15",
    "2027-01-06",
    "+91 98765 43210",
    "Ask for a new password",
])("%s is a text", (text) => expect(kindOf(text)).toBe("text"));

test.each([
    "xK9!mPq2",
    "xK9mPq2LvN8r",
    "Password: hello",
    "PIN is 1234",
    "4111 1111 1111 1111",
])("%s looks like a secret", (text) => expect(kindOf(text)).toBe("secret"));

test("a long text with a password is a note", () => {
    expect(kindOf(`Password: hello ${"and more ".repeat(30)}`)).toBe("text");
});
