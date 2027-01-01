import { expect, test } from "vitest";
import { newId, readTime, textTools } from "./text-tools";

test("changes a text and back, also with special letters", async () => {
    const { json, jsonShort, toBase64, fromBase64, toAddress, fromAddress } =
        textTools;

    expect(jsonShort.run(json.run('{"a": [1]}'))).toBe('{"a":[1]}');
    expect(fromBase64.run(toBase64.run("Café 🙂"))).toBe("Café 🙂");
    expect(fromAddress.run(toAddress.run("a b&c=é"))).toBe("a b&c=é");
    expect(await textTools.hash.run("abc")).toBe(
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
    );
    expect(() => json.run("{")).toThrow();
});

test("finds the time in an ID, a number and a date", () => {
    const now = Date.UTC(2026, 11, 31, 10);
    const id = newId(now);

    expect(id).toMatch(/^[\da-f]{8}-[\da-f]{4}-7[\da-f]{3}-[89ab][\da-f]{3}-/);
    expect(readTime(id)?.getTime()).toBe(now);
    expect(readTime(String(now))?.getTime()).toBe(now);
    expect(readTime(String(now / 1000))?.getTime()).toBe(now);
    expect(readTime("2026-12-31T10:00:00Z")?.getTime()).toBe(now);
    expect(readTime("soon")).toBeNull();
});
