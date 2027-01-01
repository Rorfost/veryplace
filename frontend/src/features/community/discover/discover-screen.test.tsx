import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { takeTap } from "@/features/wanted-tap/wanted-tap";
import type { PublicCollection } from "../queries";
import { DiscoverScreen } from "./discover-screen";

vi.mock("next/link", () => import("@/test/next-link"));
// The page changes its address in an effect, where the shared fake address waits forever.
vi.mock("next/navigation", () => ({
    useSearchParams: () => new URLSearchParams(window.location.search),
}));

const readingList: PublicCollection = {
    id: "c1",
    name: "Books about the sea",
    description: null,
    coverPattern: null,
    coverUrl: null,
    things: 4,
    path: "/s/books",
    publishedAt: "2027-01-01T10:00:00Z",
    author: { username: "mia", name: "Mia", photoUrl: null },
    thanks: 2,
    saves: 1,
    isThanked: false,
    isMine: false,
};

const send = vi.fn(async (address: string, options: RequestInit) =>
    options.method === "PUT"
        ? new Response(null, { status: 204 })
        : Response.json({
              collections: address.includes("nothing") ? [] : [readingList],
              nextCursor: null,
          }),
);

const addresses = () => send.mock.calls.map(([address]) => address);

function open(isLoggedIn: boolean, address = "/discover") {
    window.history.replaceState(null, "", address);
    render(<DiscoverScreen isLoggedIn={isLoggedIn} />, {
        wrapper: QueryProvider,
    });

    return userEvent.setup();
}

const heart = () =>
    screen.findByRole("button", { name: /^Thank you for “Books/ });

beforeEach(() => {
    send.mockClear();
    sessionStorage.clear();
    document.cookie = "XSRF-TOKEN=token; path=/";
    vi.stubGlobal("fetch", send);
});

test("a visitor sees public collections, and logs in only to take part", async () => {
    const user = open(false);

    expect(
        await screen.findByRole("link", { name: "Books about the sea" }),
    ).toHaveAttribute("href", "/s/books");
    expect(screen.queryByRole("radio", { name: "Following" })).toBeNull();

    await user.click(await heart());
    expect(
        await screen.findByRole("dialog", { name: "Log in to say thank you" }),
    ).toBeVisible();
    expect(takeTap()).toMatchObject({ kind: "thank", collectionId: "c1" });
    expect(send.mock.calls.some(([, { method }]) => method === "PUT")).toBe(
        false,
    );
});

test("one tap of a user says thank you", async () => {
    const user = open(true);

    await user.click(await heart());
    await waitFor(() =>
        expect(send).toHaveBeenCalledWith(
            "/api/v1/public-collections/c1/thanks",
            expect.objectContaining({ method: "PUT" }),
        ),
    );
});

test("the address keeps the search, and the browser gets no extra steps to go back", async () => {
    const steps = window.history.length;
    const user = open(true, "/discover?show=following");

    await waitFor(() =>
        expect(addresses()).toContain("/api/v1/followed-collections"),
    );

    await user.type(screen.getByRole("searchbox"), "nothing");
    expect(
        await screen.findByText("Nothing found for “nothing”."),
    ).toBeVisible();
    expect(window.location.search).toContain("search=nothing");

    await user.click(screen.getByRole("button", { name: "Clear search" }));
    expect(
        await screen.findByRole("link", { name: "Books about the sea" }),
    ).toBeVisible();
    expect(window.history).toHaveLength(steps);
});
