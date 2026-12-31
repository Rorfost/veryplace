import { screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { backend, installAccessApp, openAccessPage } from "@/test/access-app";
import { saveJoinKey, takeJoinKey } from "./join-key";
import { JoinScreen } from "./join-screen";

const replace = vi.fn();
vi.mock("next/link", () => import("@/test/next-link"));
vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));

installAccessApp();

beforeEach(() => {
    replace.mockReset();
    takeJoinKey();
});

test("opens the thing for a visitor who wants to edit", async () => {
    backend.joined.body = { kind: "COLLECTION", itemId: "goa" };
    saveJoinKey("visit-1");
    openAccessPage(<JoinScreen />);

    await waitFor(() =>
        expect(replace).toHaveBeenCalledWith("/collections/goa"),
    );
    const requests = backend.requests.filter(
        ({ path }) => path === "/joined-things",
    );
    expect(requests).toHaveLength(1);
    expect(requests[0].headers.get("X-Visit-Key")).toBe("visit-1");
    expect(takeJoinKey()).toBeUndefined();
});

test("asks for the link again without a key", async () => {
    openAccessPage(<JoinScreen />);

    expect(await screen.findByText("Open the link once more")).toBeVisible();
    expect(backend.requests).toEqual([]);
});

test("says why somebody cannot edit", async () => {
    backend.joined = {
        status: 403,
        body: { code: "CANNOT_JOIN", detail: "The owner ended your access." },
    };
    saveJoinKey("visit-1");
    openAccessPage(<JoinScreen />);

    expect(
        await screen.findByText("The owner ended your access."),
    ).toBeVisible();
    expect(replace).not.toHaveBeenCalled();
});
