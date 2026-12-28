import { expect, test, vi } from "vitest";
import { isGuestSharingOn } from "./guest-sharing-state";

// Both work only inside Next.js.
vi.mock("next/cache", () => ({ cacheLife: vi.fn() }));
vi.mock("next/server", () => ({ connection: vi.fn() }));

test.each([true, false])(
    "the backend says if it is on (%s)",
    async (enabled) => {
        vi.stubGlobal("fetch", async () => Response.json({ enabled }));

        expect(await isGuestSharingOn()).toBe(enabled);
    },
);

test("it is off when the backend does not answer, or has a problem", async () => {
    vi.stubGlobal("fetch", async () => Response.json({}, { status: 503 }));
    expect(await isGuestSharingOn()).toBe(false);

    vi.stubGlobal("fetch", async () => {
        throw new TypeError("fetch failed");
    });
    expect(await isGuestSharingOn()).toBe(false);
});
