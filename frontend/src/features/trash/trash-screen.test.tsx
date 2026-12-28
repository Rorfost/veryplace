import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import type { TrashedItem } from "./queries";
import { TrashScreen } from "./trash-screen";

const push = vi.fn();
vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

const PAGE_SIZE = 3;

const itemOf = (
    kind: TrashedItem["kind"],
    name: string | null,
    details: Partial<TrashedItem> = {},
): TrashedItem => ({
    id: `${kind}-${name}`,
    kind,
    name,
    deletedAt: "2027-01-01T10:00:00Z",
    restoreUntil: new Date(Date.now() + 11.5 * 86_400_000).toISOString(),
    ...details,
});

let items: TrashedItem[];
let requests: string[];
/** The answer to every change, in place of the usual one. */
let problem: { status: number; code: string } | undefined;

/** A small backend for the trash. */
beforeEach(() => {
    items = [
        itemOf("NOTE", "Packing list"),
        itemOf("TASK", "Buy tickets"),
        itemOf("BOOKMARK", "trains.example/goa"),
    ];
    requests = [];
    problem = undefined;
    push.mockReset();
    document.cookie = "XSRF-TOKEN=token; path=/";

    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options: RequestInit) => {
            const url = new URL(address, "http://localhost");
            const path = decodeURIComponent(
                url.pathname.replace("/api/v1", ""),
            );
            const method = options.method ?? "GET";

            if (method === "GET") {
                const start = Number(url.searchParams.get("cursor") ?? 0);
                const end = start + PAGE_SIZE;

                return Response.json({
                    items: items.slice(start, end),
                    nextCursor: items.length > end ? String(end) : null,
                });
            }

            requests.push(`${method} ${path}`);

            if (problem) {
                return Response.json(
                    { code: problem.code, detail: `Problem: ${problem.code}` },
                    { status: problem.status },
                );
            }

            items =
                path === "/trash"
                    ? []
                    : items.filter(({ id }) => !path.includes(id));

            return method === "DELETE"
                ? new Response(null, { status: 204 })
                : Response.json({});
        }),
    );
});

function openTrash() {
    render(
        <>
            <TrashScreen />
            <Toaster />
        </>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

const button = (name: string) => screen.findByRole("button", { name });

/** The question before something is gone for good. */
async function answerQuestion(
    user: ReturnType<typeof userEvent.setup>,
    answer: string,
) {
    const question = await screen.findByRole("alertdialog");
    await user.click(within(question).getByRole("button", { name: answer }));
}

test("shows what every item is, and how long it stays", async () => {
    items[1] = itemOf("TASK", "Buy tickets", {
        restoreUntil: new Date(Date.now() + 3_600_000).toISOString(),
    });
    items[2] = itemOf("NOTE", null);
    openTrash();

    const rows = await screen.findAllByRole("listitem");
    expect(rows[0]).toHaveTextContent("Packing list");
    expect(rows[0]).toHaveTextContent("Note, deleted 1 January 2027");
    expect(rows[0]).toHaveTextContent("12 days left");
    expect(rows[1]).toHaveTextContent("Last day");
    expect(rows[2]).toHaveTextContent("Empty note");
});

test("explains an empty trash", async () => {
    items = [];
    openTrash();

    expect(await screen.findByText(/^The trash is empty/)).toBeVisible();
    expect(screen.queryByRole("button", { name: "Empty trash" })).toBeNull();
});

test.each([
    ["NOTE", "notes", "Note restored", "/notes/NOTE-Trip"],
    ["TASK", "tasks", "Task restored", "/tasks/TASK-Trip"],
    ["BOOKMARK", "bookmarks", "Bookmark restored", "/bookmarks"],
    ["FILE", "files", "File restored", "/files/FILE-Trip"],
] as const)(
    "restores and opens an item: %s",
    async (kind, address, message, page) => {
        items = [itemOf(kind, "Trip")];
        const user = openTrash();

        await user.click(await button("Restore Trip"));

        expect(await screen.findByText(message)).toBeVisible();
        expect(requests).toEqual([`POST /${address}/${kind}-Trip/restore`]);
        expect(await screen.findByText(/^The trash is empty/)).toBeVisible();
        // The button is gone, so the focus needs a new place.
        expect(
            screen.getByRole("region", { name: "Deleted items" }),
        ).toHaveFocus();

        await user.click(await button("Open"));
        expect(push).toHaveBeenCalledWith(page);
    },
);

test("says why an item cannot come back, and keeps it", async () => {
    problem = { status: 409, code: "BOOKMARK_EXISTS" };
    const user = openTrash();

    await user.click(await button("Restore trains.example/goa"));

    expect(await screen.findByText("Problem: BOOKMARK_EXISTS")).toBeVisible();
    expect(await button("Restore trains.example/goa")).toBeEnabled();
});

test("takes an item away that is gone already", async () => {
    problem = { status: 404, code: "NOTE_NOT_FOUND" };
    const user = openTrash();
    const restore = await button("Restore Packing list");
    items = items.slice(1);

    await user.click(restore);

    await waitFor(() => expect(restore).not.toBeInTheDocument());
    expect(await button("Restore Buy tickets")).toBeVisible();
});

test("deletes one item forever, but only after a question", async () => {
    const user = openTrash();

    await user.click(await button("Delete Buy tickets forever"));
    await answerQuestion(user, "Cancel");
    expect(requests).toEqual([]);

    await user.click(await button("Delete Buy tickets forever"));
    await answerQuestion(user, "Delete forever");

    await waitFor(() =>
        expect(screen.queryByText("Buy tickets")).not.toBeInTheDocument(),
    );
    expect(requests).toEqual(["DELETE /trash/TASK/TASK-Buy tickets"]);
    expect(screen.getByText("Packing list")).toBeVisible();
});

test("empties the trash, but only after a question", async () => {
    const user = openTrash();

    await user.click(await button("Empty trash"));
    expect(requests).toEqual([]);
    await answerQuestion(user, "Empty trash");

    expect(await screen.findByText(/^The trash is empty\. /)).toBeVisible();
    expect(requests).toEqual(["DELETE /trash"]);
});

test("keeps everything when the trash cannot be emptied", async () => {
    problem = { status: 500, code: "INTERNAL_ERROR" };
    const user = openTrash();

    await user.click(await button("Empty trash"));
    await answerQuestion(user, "Empty trash");

    const question = await screen.findByRole("alertdialog");
    expect(
        await within(question).findByText("Problem: INTERNAL_ERROR"),
    ).toBeVisible();
    expect(screen.getByText("Packing list")).toBeInTheDocument();
});

test("shows older items, and moves them up when one is gone", async () => {
    items.push(itemOf("FILE", "photo.jpg"));
    const user = openTrash();

    await screen.findByText("Packing list");
    expect(screen.queryByText("photo.jpg")).not.toBeInTheDocument();

    await user.click(await button("Restore Packing list"));

    expect(await screen.findByText("photo.jpg")).toBeVisible();
    expect(screen.queryByRole("button", { name: "Show older" })).toBeNull();
});
