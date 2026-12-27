import { act, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useSyncExternalStore } from "react";
import { beforeAll, beforeEach, expect, test, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { asha } from "@/test/asha";
import { installTextLayout } from "@/test/text-layout";
import { NotesScreen } from "./notes-screen";
import type { Note } from "./queries";
import { findDrafts, saveDraft } from "./saving/drafts";

installTextLayout();

/* Next.js follows the address of the browser. This does the same. */
const { usePathname } = vi.hoisted(() => ({ usePathname: vi.fn() }));

vi.mock("next/navigation", () => ({ usePathname }));
vi.mock("next/link", () => ({
    default: ({
        onNavigate,
        prefetch,
        ...props
    }: React.ComponentProps<"a"> & {
        onNavigate: (event: { preventDefault: () => void }) => void;
        prefetch: boolean;
    }) => (
        <a
            {...props}
            data-prefetch={prefetch}
            onClick={(event) => {
                event.preventDefault();
                onNavigate(event);
            }}
        />
    ),
}));

const words = (text: string) => ({
    type: "doc",
    content: [{ type: "paragraph", content: [{ type: "text", text }] }],
});

const noteOf = (id: string, title: string | null, text: string): Note => ({
    id,
    title,
    content: words(text),
    folderId: null,
    tagIds: [],
    pinned: false,
    version: 1,
    createdAt: "2027-01-01T10:00:00Z",
    changedAt: "2027-01-01T10:00:00Z",
});

type Request = { method: string; path: string; body?: Partial<Note> };

let saved: Map<string, Note>;
let trash: Map<string, Note>;
let requests: Request[];
let isOffline: boolean;

const problem = (status: number, code: string) =>
    Response.json({ code, detail: `Problem: ${code}` }, { status });

/** A small backend with the same rules for the version. */
function answer({ method, path, body }: Request) {
    const [, , id, action] = path.split("/");
    const note = saved.get(id);

    if (path === "/notes" && method === "GET") {
        const items = [...saved.values()].map(({ content, ...note }) => ({
            ...note,
            preview: content.content![0].content![0].text,
        }));

        return Response.json({ items, nextCursor: null });
    }

    if (path === "/notes") {
        const created = { ...noteOf(body!.id!, null, ""), ...body, version: 0 };
        saved.set(created.id, created);

        return Response.json(created, { status: 201 });
    }

    if (action === "restore") {
        const old = trash.get(id);

        if (!old) {
            return problem(404, "NOTE_NOT_FOUND");
        }

        saved.set(id, old);
        return Response.json(old);
    }

    if (!note) {
        return problem(404, "NOTE_NOT_FOUND");
    }

    if (method === "DELETE") {
        saved.delete(id);
        trash.set(id, note);

        return new Response(null, { status: 204 });
    }

    if (action === "text" && body!.version !== note.version) {
        return problem(409, "NOTE_CHANGED");
    }

    if (method === "PATCH") {
        const version = note.version + (action === "text" ? 1 : 0);
        saved.set(id, { ...note, ...body, version });
    }

    return Response.json(saved.get(id));
}

/** The screen loads it when it needs it. The first time takes a moment. */
beforeAll(() => import("./open-note/note-pane"));

beforeEach(() => {
    saved = new Map([
        ["n1", noteOf("n1", "Trip", "Six days by the sea")],
        ["n2", noteOf("n2", null, "Call the electrician")],
    ]);
    trash = new Map();
    requests = [];
    isOffline = false;
    document.cookie = "XSRF-TOKEN=token; path=/";

    vi.stubGlobal("scrollTo", vi.fn());
    vi.stubGlobal(
        "fetch",
        vi.fn(async (address: string, options: RequestInit) => {
            if (isOffline) {
                throw new TypeError("Failed to fetch");
            }

            const request = {
                method: options.method ?? "GET",
                path: address.replace("/api/v1", "").replace(/\?.*/, ""),
                body: options.body
                    ? JSON.parse(String(options.body))
                    : undefined,
            };
            requests.push(request);

            return answer(request);
        }),
    );

    const listeners = new Set<() => void>();
    const tell = () => act(() => listeners.forEach((listener) => listener()));

    for (const change of ["pushState", "replaceState"] as const) {
        const original = History.prototype[change];

        vi.spyOn(window.history, change).mockImplementation((...values) => {
            original.apply(window.history, values);
            tell();
        });
    }

    usePathname.mockImplementation(() =>
        useSyncExternalStore(
            (listener) => {
                listeners.add(listener);
                return () => listeners.delete(listener);
            },
            () => window.location.pathname,
        ),
    );
});

async function open(address: string) {
    window.history.replaceState(null, "", address);

    render(
        <LoginWatcher account={asha}>
            <NotesScreen />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
    await screen.findByRole("textbox", { name: "Text of the note" });

    return userEvent.setup();
}

const text = () => screen.findByRole("textbox", { name: "Text of the note" });
const title = () => screen.getByRole("textbox", { name: "Title" });
const row = (name: string | RegExp) => screen.findByRole("link", { name });
const press = (name: string) => screen.getByRole("button", { name });
const writes = () => requests.filter(({ path }) => path.endsWith("/text"));
const isSaved = () =>
    waitFor(() => expect(screen.getByText("Saved")).toBeVisible(), {
        timeout: 4000,
    });

test("an empty note waits next to the list, and gets an address with the first letter", async () => {
    const user = await open("/notes");
    await row(/Trip/);
    expect(await row(/^Call the electrician/)).toBeVisible();
    expect(screen.queryByText("Saved")).not.toBeInTheDocument();

    await user.type(title(), "Shopping{Enter}");
    expect(await text()).toHaveFocus();
    expect(window.location.pathname).toMatch(/^\/notes\/[0-9a-f-]{36}$/);
    expect(title()).toHaveValue("Shopping");

    await isSaved();
    const created = requests.find(({ method }) => method === "POST")!.body!;
    expect(created).toMatchObject({ title: "Shopping" });
    expect(window.location.pathname).toBe(`/notes/${created.id}`);
    expect(await row(/^Shopping/)).toHaveAttribute("aria-current", "page");
    expect(localStorage).toHaveLength(0);

    // Another new note is really a new one.
    await user.click(await row("New note"));
    expect(title()).toHaveValue("");
    expect(await text()).toHaveFocus();
});

test("opens a note, saves a change and shows it in the list", async () => {
    const user = await open("/notes/n1");
    expect(title()).toHaveValue("Trip");
    expect(await text()).toHaveTextContent("Six days by the sea");

    await user.type(title(), " to Goa");
    await isSaved();

    expect(writes()).toEqual([
        {
            method: "PATCH",
            path: "/notes/n1/text",
            body: expect.objectContaining({ title: "Trip to Goa", version: 1 }),
        },
    ]);
    expect(await row(/^Trip to Goa/)).toBeVisible();
});

test("saves at once when the user opens another note", async () => {
    const user = await open("/notes/n1");

    await user.type(title(), "!");
    await user.click(await row(/^Call the electrician/));

    await waitFor(() => expect(saved.get("n1")!.title).toBe("Trip!"));
    expect(await text()).toHaveTextContent("Call the electrician");
    expect(title()).toHaveValue("");

    await user.click(await row(/^Trip!/));
    expect(title()).toHaveValue("Trip!");
});

test("pins a note", async () => {
    const user = await open("/notes/n1");

    await user.click(press("Pin to the top"));

    expect(press("Pin to the top")).toHaveAttribute("aria-pressed", "true");
    expect(
        within(await row(/^Trip/)).getByRole("img", { name: "Pinned" }),
    ).toBeVisible();
    await waitFor(() => expect(saved.get("n1")!.pinned).toBe(true));
});

test("deletes a note, and Undo brings it back with the last words", async () => {
    const user = await open("/notes/n1");

    await user.type(title(), "!");
    await user.click(press("More"));
    await user.click(
        await screen.findByRole("menuitem", { name: "Delete note" }),
    );

    await waitFor(() => expect(window.location.pathname).toBe("/notes"));
    await waitFor(() =>
        expect(
            screen.queryByRole("link", { name: /^Trip/ }),
        ).not.toBeInTheDocument(),
    );

    const message = (await screen.findByText("Note deleted")).closest(
        "[data-slot=toast]",
    ) as HTMLElement;
    await user.click(within(message).getByRole("button", { name: "Undo" }));

    await waitFor(() => expect(window.location.pathname).toBe("/notes/n1"));
    await waitFor(() => expect(title()).toHaveValue("Trip!"));
    expect(await row(/^Trip!/)).toBeVisible();
});

test("keeps both texts when another device changed the note", async () => {
    const user = await open("/notes/n1");
    saved.set("n1", {
        ...noteOf("n1", "Mumbai", "From the phone"),
        version: 2,
    });

    await user.type(title(), " to Goa");
    expect(
        await screen.findByText(
            "This note changed on another device",
            undefined,
            { timeout: 4000 },
        ),
    ).toBeVisible();
    expect(saved.get("n1")!.title).toBe("Mumbai");

    await user.click(press("Keep both"));
    await waitFor(() => expect(saved.size).toBe(3), { timeout: 4000 });

    const second = [...saved.values()].at(-1)!;
    expect(second.title).toBe("Trip to Goa");
    expect(window.location.pathname).toBe(`/notes/${second.id}`);
    expect(saved.get("n1")!.title).toBe("Mumbai");
    await isSaved();
    expect(findDrafts(asha.id)).toEqual([]);
});

test("or takes the other text", async () => {
    const user = await open("/notes/n1");
    saved.set("n1", {
        ...noteOf("n1", "Mumbai", "From the phone"),
        version: 2,
    });

    await user.type(title(), " to Goa");
    await user.click(
        await screen.findByRole(
            "button",
            { name: "Use the other text" },
            { timeout: 4000 },
        ),
    );

    expect(title()).toHaveValue("Mumbai");
    expect(await text()).toHaveTextContent("From the phone");
    expect(saved.size).toBe(2);
    expect(findDrafts(asha.id)).toEqual([]);
});

test("brings back a note that another device deleted", async () => {
    const user = await open("/notes/n1");
    trash.set("n1", saved.get("n1")!);
    saved.delete("n1");

    await user.type(title(), " to Goa");
    await user.click(
        await screen.findByRole(
            "button",
            { name: "Bring it back" },
            { timeout: 4000 },
        ),
    );

    await waitFor(() => expect(saved.get("n1")!.title).toBe("Trip to Goa"));
    await isSaved();
});

test("without a connection, the text stays in the browser and is sent later", async () => {
    const user = await open("/notes/n1");
    isOffline = true;

    await user.type(title(), " to Goa");
    expect(
        await screen.findByText(
            "We cannot reach VeryPlace right now",
            undefined,
            { timeout: 4000 },
        ),
    ).toBeVisible();
    expect(screen.getByText(/Your text is safe in this browser/)).toBeVisible();
    expect(findDrafts(asha.id)).toMatchObject([{ title: "Trip to Goa" }]);

    isOffline = false;
    act(() => void window.dispatchEvent(new Event("online")));

    await isSaved();
    expect(saved.get("n1")!.title).toBe("Trip to Goa");
    expect(findDrafts(asha.id)).toEqual([]);
});

test("sends the texts of the last visit, and shows the ones that need the user", async () => {
    const draft = { content: words("Written in the train"), version: 1 };
    saved.set("n2", { ...saved.get("n2")!, version: 7 });
    saveDraft(asha.id, { ...draft, noteId: "n1", title: "Goa" });
    saveDraft(asha.id, { ...draft, noteId: "n2", title: "Electrician" });

    const user = await open("/notes");

    const waiting = await screen.findByText("Not saved yet", undefined, {
        timeout: 4000,
    });
    expect(saved.get("n1")!.title).toBe("Goa");
    expect(saved.get("n2")!.title).toBeNull();

    const alert = waiting.closest<HTMLElement>("[data-slot=alert]")!;
    expect(within(alert).getAllByRole("link")).toHaveLength(1);
    await user.click(within(alert).getByRole("link", { name: "Electrician" }));

    expect(title()).toHaveValue("Electrician");
    expect(
        await screen.findByText(
            "This note changed on another device",
            undefined,
            { timeout: 4000 },
        ),
    ).toBeVisible();
});

test("says so when a note does not exist", async () => {
    window.history.replaceState(null, "", "/notes/other");
    render(
        <LoginWatcher account={asha}>
            <NotesScreen />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    expect(await screen.findByText("This note does not exist")).toBeVisible();
});
