import { act, renderHook } from "@testing-library/react";
import { afterEach, expect, test } from "vitest";
import { lockSecret, unlockSecret, useSecretKey } from "./secret-lock";

afterEach(() => void (window.location.hash = ""));

test.each([
    ["a password", "mango-2026!"],
    ["one letter", "a"],
    ["lines and other scripts", "Wi-Fi: घर\n\tकोड: 🌴 1234 \n"],
    ["the longest secret", "🌴".repeat(10_000)],
])("only the key unlocks %s", async (_, text) => {
    const { encryptedText, key } = await lockSecret(text);

    expect(await unlockSecret(encryptedText, key)).toBe(text);

    // What our server accepts.
    expect(encryptedText).toMatch(/^[A-Za-z0-9_-]{39,53371}$/);
    expect(key).toMatch(/^[A-Za-z0-9_-]{43}$/);
});

test("the same secret never looks the same twice", async () => {
    const first = await lockSecret("mango-2026!");
    const second = await lockSecret("mango-2026!");

    expect(first.key).not.toBe(second.key);
    expect(first.encryptedText).not.toBe(second.encryptedText);
    await expect(
        unlockSecret(first.encryptedText, second.key),
    ).rejects.toThrow();
});

test("a changed secret does not open", async () => {
    const { encryptedText, key } = await lockSecret("Pay 100 to Asha");
    const other = encryptedText[20] === "A" ? "B" : "A";
    const changed =
        encryptedText.slice(0, 20) + other + encryptedText.slice(21);

    await expect(unlockSecret(changed, key)).rejects.toThrow();
});

// Made with OpenSSL, so we know that this is the normal form of the lock.
test("unlocks a secret from another program", async () => {
    expect(
        await unlockSecret(
            "AAECAwQFBgcICQoLKmO4fKrI8Cu_d7arQXb02VFKWHsfTzUKrws-eVVh4cI",
            "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8",
        ),
    ).toBe("mango-2026! 🌴");
});

test("reads the key from the address, also when it changes later", () => {
    const { result } = renderHook(() => useSecretKey());
    const changeTo = (hash: string) =>
        act(() => {
            window.location.hash = hash;
            window.dispatchEvent(new HashChangeEvent("hashchange"));
        });

    expect(result.current).toBeNull();

    changeTo("a".repeat(42));
    expect(result.current).toBeNull();

    changeTo("a".repeat(43));
    expect(result.current).toBe("a".repeat(43));
});
