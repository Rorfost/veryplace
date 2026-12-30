import { Activity } from "react";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import type { FoundItem } from "./queries";
import { SearchScreen } from "./search-screen";

vi.mock("next/navigation", () => import("@/test/next-address"));
vi.mock("next/link", () => import("@/test/next-link"));

const PAGE_SIZE = 3;

const itemOf = (
    kind: FoundItem["kind"],
    name: string | null,
    details: Partial<FoundItem> = {},
): FoundItem => ({
    id: `${kind}-1`,
    kind,
    name,
    found: null,
    url: null,
    owner: null,
    savedAt: "2027-01-01T10:00:00Z",
    ...details,
});

type Request = {
    words: string;
    kind?: string;
    period?: string;
    cursor?: string;
    collectionId?: string;
};

let items: FoundItem[];
let collections: FoundItem[];
let requests: Request[];
let isBroken: boolean;

/** A small backend for the search. */
beforeEach(() => {
    items = [itemOf("NOTE", "Goa trip")];
    collections = [];
    requests = [];
    isBroken = false;
    document.cookie = "XSRF-TOKEN=token; path=/";
    window.matchMedia = () => ({ matches: true }) as MediaQueryList;

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options: RequestInit) => {
            if (address === "/api/v1/collections") {
                return Response.json({ items: [{ id: "c1", name: "Trips" }] });
            }

            // The words are private, so they must not be in an address.
            expect(address).toBe("/api/v1/search");

            const request = JSON.parse(String(options.body)) as Request;
            requests.push(request);

            if (isBroken) {
                return Response.json(
                    { code: "INTERNAL_ERROR", detail: "Something went wrong." },
                    { status: 500 },
                );
            }

            const start = Number(request.cursor ?? 0);
            const end = start + PAGE_SIZE;
            const found = items.filter(
                ({ kind }) => !request.kind || kind === request.kind,
            );

            return Response.json({
                collections: start === 0 && !request.kind ? collections : [],
                items: found.slice(start, end),
                nextCursor: found.length > end ? String(end) : null,
            });
        }),
    );
});

function openSearch() {
    render(<SearchScreen />, { wrapper: QueryProvider });

    return userEvent.setup();
}

const box = () =>
    screen.getByRole("searchbox", { name: "Search everything you have" });

test("the user can write at once, and one search has the whole word", async () => {
    const user = openSearch();
    expect(box()).toHaveFocus();
    expect(screen.getByText(/^Find your collections, notes,/)).toBeVisible();

    await user.keyboard("goa ");

    expect(await screen.findByRole("link", { name: "Goa trip" })).toBeVisible();
    expect(requests).toEqual([{ words: "goa" }]);
    expect(window.location.href).not.toContain("goa");
});

test.each([
    ["NOTE", "/notes/NOTE-1"],
    ["TASK", "/tasks/TASK-1"],
    ["FILE", "/files/FILE-1"],
    ["LINK", "/links/LINK-1"],
    ["TEXT", "/texts/TEXT-1"],
    ["SECRET", "/secrets"],
] as const)("a result opens its item: %s", async (kind, address) => {
    items = [itemOf(kind, "Goa")];
    const user = openSearch();

    await user.type(box(), "goa");

    expect(await screen.findByRole("link", { name: "Goa" })).toHaveAttribute(
        "href",
        address,
    );
});

test("a bookmark opens its website in a new tab", async () => {
    const url = "https://hotel.example/goa";
    items = [itemOf("BOOKMARK", "Goa hotel", { url })];
    const user = openSearch();

    await user.type(box(), "goa");

    const link = await screen.findByRole("link", { name: /Goa hotel/ });
    expect(link).toHaveAttribute("href", url);
    expect(link).toHaveAttribute("target", "_blank");
    expect(link).toHaveAttribute("rel", "noreferrer");
});

test("says what a result is, and marks the words", async () => {
    items = [
        itemOf("NOTE", "Plan", { found: "…the train to Goa" }),
        itemOf("TEXT", null),
    ];
    const user = openSearch();

    await user.type(box(), "goa tra");

    const [note, text] = await screen.findAllByRole("listitem");
    expect(note).toHaveTextContent("Note, 1 January 2027");
    expect(
        [...note.querySelectorAll("mark")].map((mark) => mark.textContent),
    ).toEqual(["tra", "Goa"]);
    expect(within(text).getByRole("link")).toHaveTextContent("Empty text");
});

test("without a result, one click starts again", async () => {
    items = [];
    const user = openSearch();
    await user.type(box(), "delhi");
    expect(await screen.findByText("Nothing found for “delhi”.")).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Clear search" }));

    expect(box()).toHaveValue("");
    expect(box()).toHaveFocus();
    expect(
        await screen.findByText(/^Find your collections, notes,/),
    ).toBeVisible();
});

test("shows only one kind, and only from the last days", async () => {
    items = [itemOf("NOTE", "Goa note"), itemOf("TASK", "Goa task")];
    const user = openSearch();
    await user.type(box(), "goa");
    expect(await screen.findAllByRole("listitem")).toHaveLength(2);

    await user.click(screen.getByRole("button", { name: "Kind: All kinds" }));
    await user.click(
        await screen.findByRole("menuitemcheckbox", { name: "Tasks" }),
    );

    await waitFor(() =>
        expect(screen.getAllByRole("listitem")).toHaveLength(1),
    );
    expect(screen.getByRole("link", { name: "Goa task" })).toBeVisible();
    expect(screen.getByRole("button", { name: "Kind: Tasks" })).toBeVisible();

    await user.click(screen.getByRole("button", { name: "Time: Any time" }));
    await user.click(
        await screen.findByRole("menuitemcheckbox", { name: "Last 7 days" }),
    );

    await waitFor(() =>
        expect(requests.at(-1)).toEqual({
            words: "goa",
            kind: "TASK",
            period: "WEEK",
        }),
    );
});

test("when a filter hides everything, one click takes it away", async () => {
    const user = openSearch();
    await user.click(screen.getByRole("button", { name: "Kind: All kinds" }));
    await user.click(
        await screen.findByRole("menuitemcheckbox", { name: "Secrets" }),
    );
    await user.type(box(), "goa");
    expect(
        await screen.findByText("Nothing found here for “goa”."),
    ).toBeVisible();

    await user.click(
        screen.getByRole("button", { name: "Search in everything" }),
    );

    expect(await screen.findByRole("link", { name: "Goa trip" })).toBeVisible();
    expect(box()).toHaveValue("goa");
});

test("shows more results", async () => {
    items = [1, 2, 3, 4].map((number) =>
        itemOf("TASK", `Goa ${number}`, { id: String(number) }),
    );
    const user = openSearch();
    await user.type(box(), "goa");
    expect(await screen.findAllByRole("listitem")).toHaveLength(3);

    await user.click(screen.getByRole("button", { name: "Show more" }));

    await waitFor(() =>
        expect(screen.getAllByRole("listitem")).toHaveLength(4),
    );
    expect(requests.at(-1)).toEqual({ words: "goa", cursor: "3" });
    expect(screen.queryByRole("button", { name: "Show more" })).toBeNull();
});

test("says when the search did not work, and tries again", async () => {
    isBroken = true;
    const user = openSearch();
    await user.type(box(), "goa");
    const again = await screen.findByRole(
        "button",
        { name: "Try again" },
        // The app first tries again by itself.
        { timeout: 5000 },
    );

    isBroken = false;
    await user.click(again);

    expect(await screen.findByRole("link", { name: "Goa trip" })).toBeVisible();
});

test.each([
    { device: "computer", hover: true, hasFocus: true },
    // The keyboard of the phone would hide the results.
    { device: "phone", hover: false, hasFocus: false },
])(
    "who comes back to the results on a $device can go on",
    async ({ hover, hasFocus }) => {
        window.matchMedia = () => ({ matches: hover }) as MediaQueryList;
        const user = userEvent.setup();
        const page = (mode: "visible" | "hidden") => (
            <Activity mode={mode}>
                <SearchScreen />
            </Activity>
        );
        const app = render(page("visible"), { wrapper: QueryProvider });
        await user.type(box(), "goa");
        const link = await screen.findByRole("link", { name: "Goa trip" });
        link.focus();

        // Next.js does this when another page opens, and when the user comes back.
        app.rerender(page("hidden"));
        app.rerender(page("visible"));

        expect(box()).toHaveValue("goa");
        expect(link).toBeVisible();
        expect(document.activeElement === box()).toBe(hasFocus);
    },
);

test("shows collections first, and they cannot go into another one", async () => {
    collections = [itemOf("COLLECTION", "Goa 2027")];
    const user = openSearch();
    await user.keyboard("goa");

    const rows = await screen.findAllByRole("listitem");
    expect(within(rows[0]).getByRole("link")).toHaveAttribute(
        "href",
        "/collections/COLLECTION-1",
    );
    expect(within(rows[0]).queryByRole("button")).toBeNull();
    expect(within(rows[1]).getByRole("button")).toBeVisible();
});

test("the page of a collection leads to a search only in it", async () => {
    window.history.replaceState(null, "", "/search?collection=c1");
    const user = openSearch();
    await user.keyboard("goa");

    await screen.findByRole("link", { name: /Goa trip/ });
    expect(requests.at(-1)).toEqual({ words: "goa", collectionId: "c1" });
    expect(
        screen.getByRole("combobox", { name: "Show collection: Trips" }),
    ).toBeVisible();
    window.history.replaceState(null, "", "/search");
});
