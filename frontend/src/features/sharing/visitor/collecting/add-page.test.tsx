import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { AddPage } from "./add-page";
import type { CollectingPage } from "./queries";

const page: CollectingPage = {
    name: "Photos of the trip",
    description: null,
    owner: { name: "Raj", username: null },
    needsLogin: false,
    isLoggedIn: false,
    maxThings: 10,
    left: 10,
    showsThings: false,
    things: [],
    mine: [],
};

let sent: { path: string; body: unknown; key: string | null }[];

beforeEach(() => {
    sent = [];
    localStorage.clear();
    document.cookie = "XSRF-TOKEN=token; path=/";
    vi.stubGlobal(
        "fetch",
        vi.fn(async (path: string, options: RequestInit) => {
            sent.push({
                path,
                body: options.body ? JSON.parse(String(options.body)) : null,
                key: new Headers(options.headers).get("X-Browser-Key"),
            });

            return new Response(null, { status: 204 });
        }),
    );
});

function open(changes: Partial<CollectingPage> = {}) {
    render(<AddPage visitKey="visit" page={{ ...page, ...changes }} />, {
        wrapper: QueryProvider,
    });

    return userEvent.setup();
}

test("without an account, a name is needed, and websites and notes both work", async () => {
    const user = open();
    const box = screen.getByLabelText("A note or a website");

    await user.type(box, "hotel.example");
    await user.click(screen.getByRole("button", { name: "Send" }));
    expect(screen.getByText(/Write your name/)).toBeVisible();
    expect(sent).toEqual([]);

    await user.type(screen.getByLabelText("Your name"), "Mia");
    await user.click(screen.getByRole("button", { name: "Send" }));
    expect(await screen.findByText(/Thank you! 1 thing sent/)).toBeVisible();

    await user.type(box, "Bring a hat");
    await user.click(screen.getByRole("button", { name: "Send" }));

    await waitFor(() => expect(sent).toHaveLength(2));
    expect(sent.map(({ body }) => body)).toEqual([
        { url: "hotel.example", senderName: "Mia" },
        { text: "Bring a hat", senderName: "Mia" },
    ]);
    // The same key each time, so the browser finds its things again.
    expect(sent[0].key).toHaveLength(64);
    expect(sent[1].key).toBe(sent[0].key);
});

test("a file that is too large never starts", async () => {
    const user = open();
    const large = new File(["x"], "film.mp4");
    Object.defineProperty(large, "size", { value: 11 * 1024 * 1024 });

    await user.type(screen.getByLabelText("Your name"), "Mia");
    await user.upload(screen.getByLabelText("Files from this device"), large);

    expect(
        await screen.findByText(/film.mp4 is larger than 10 MB/),
    ).toBeVisible();
    expect(sent).toEqual([]);
});

test("the owner can ask for a login, and what is kept cannot be taken back", () => {
    open({
        needsLogin: true,
        mine: [
            {
                id: "m1",
                kind: "NOTE",
                title: "Hats",
                text: null,
                url: null,
                file: null,
                addedAt: "2027-01-01T10:00:00Z",
                isKept: true,
            },
        ],
    });

    expect(screen.getByRole("link", { name: "Log in" })).toBeVisible();
    expect(screen.queryByRole("button", { name: "Send" })).toBeNull();
    expect(screen.getByText("In the collection now")).toBeVisible();
    expect(screen.queryByRole("button", { name: /Take back/ })).toBeNull();
});
