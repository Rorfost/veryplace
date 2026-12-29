import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeAll, beforeEach, expect, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import type { Group } from "@/features/groups/group-kinds";
import { NotesScreen } from "@/features/notes/notes-screen";
import type { Note } from "@/features/notes/queries";
import { asha } from "./asha";
import { someShare } from "./some-file";
import { installTextLayout } from "./text-layout";

type Request = {
    method: string;
    path: string;
    query: URLSearchParams;
    body?: Partial<Note> & { name?: string | null; turnedOff?: boolean };
};

/** A small backend for notes, folders and tags, with the same rules for the version. */
export const backend = {
    notes: new Map<string, Note>(),
    trash: new Map<string, Note>(),
    folders: [] as (Group & { notes?: number })[],
    tags: [] as Group[],
    requests: [] as Request[],
    isOffline: false,
};

export const words = (text: string) => ({
    type: "doc",
    content: [{ type: "paragraph", content: [{ type: "text", text }] }],
});

export const noteOf = (
    id: string,
    title: string | null,
    text: string,
): Note => ({
    id,
    title,
    content: words(text),
    folderId: null,
    tagIds: [],
    pinned: false,
    share: null,
    version: 1,
    createdAt: "2027-01-01T10:00:00Z",
    changedAt: "2027-01-01T10:00:00Z",
});

/** Two notes are there, and no folder and no tag. Call it at the top of a test file. */
export function installNotesApp() {
    installTextLayout();

    // The screen loads it when it needs it. The first time takes a moment.
    beforeAll(() => import("@/features/notes/open-note/note-pane"));

    beforeEach(() => {
        backend.notes = new Map([
            ["n1", noteOf("n1", "Trip", "Six days by the sea")],
            ["n2", noteOf("n2", null, "Call the electrician")],
        ]);
        backend.trash = new Map();
        backend.folders = [];
        backend.tags = [];
        backend.requests = [];
        backend.isOffline = false;
        document.cookie = "XSRF-TOKEN=token; path=/";

        vi.stubGlobal("scrollTo", vi.fn());
        vi.stubGlobal(
            "fetch",
            vi.fn(async (address: string, options: RequestInit) => {
                if (backend.isOffline) {
                    throw new TypeError("Failed to fetch");
                }

                const url = new URL(address, "http://localhost");
                const request = {
                    method: options.method ?? "GET",
                    path: url.pathname.replace("/api/v1", ""),
                    query: url.searchParams,
                    body: options.body
                        ? JSON.parse(String(options.body))
                        : undefined,
                };
                backend.requests.push(request);

                return answer(request);
            }),
        );
    });
}

function answer(request: Request) {
    switch (request.path.split("/")[1]) {
        case "note-folders":
            return answerGroups("folders", request);
        case "tags":
            return answerGroups("tags", request);
        default:
            return answerNotes(request);
    }
}

function answerGroups(
    kind: "folders" | "tags",
    { method, path, body }: Request,
) {
    const id = path.split("/")[2];
    const name = body?.name ?? "";

    if (method === "GET") {
        return Response.json({ items: backend[kind] });
    }

    if (method === "DELETE") {
        backend[kind] = backend[kind].filter((group) => group.id !== id);

        return new Response(null, { status: 204 });
    }

    if (backend[kind].some((group) => group.name === name)) {
        return problem(
            409,
            kind === "folders" ? "NOTE_FOLDER_NAME_TAKEN" : "TAG_NAME_TAKEN",
        );
    }

    const group = { id: id ?? `${kind}-${name}`, name };
    backend[kind] = [
        ...backend[kind].filter((group) => group.id !== id),
        group,
    ];

    return Response.json(group);
}

function answerNotes({ method, path, query, body }: Request) {
    const { notes, trash } = backend;
    const [, , id, action] = path.split("/");
    const note = notes.get(id);

    if (path === "/notes" && method === "GET") {
        const folder = query.get("folderId");
        const tag = query.get("tagId");
        const search = query.get("search")?.toLowerCase() ?? "";

        const items = [...notes.values()]
            .filter(({ folderId }) => !folder || folder === folderId)
            .filter(({ tagIds }) => !tag || tagIds.includes(tag))
            .map(({ content, share, ...note }) => ({
                ...note,
                isShared: share?.status === "ACTIVE",
                preview: content.content![0].content![0].text!,
                found: null,
            }))
            .filter(({ title, preview }) =>
                `${title} ${preview}`.toLowerCase().includes(search),
            );

        return Response.json({ items, nextCursor: null });
    }

    if (path === "/notes") {
        const created = { ...noteOf(body!.id!, null, ""), ...body, version: 0 };
        notes.set(created.id, created);

        return Response.json(created, { status: 201 });
    }

    if (action === "restore") {
        const old = trash.get(id);

        if (!old) {
            return problem(404, "NOTE_NOT_FOUND");
        }

        notes.set(id, old);

        return Response.json(old);
    }

    if (!note) {
        return problem(404, "NOTE_NOT_FOUND");
    }

    if (action === "analytics") {
        return Response.json({ opens: 0, days: [], websites: [], devices: [] });
    }

    if (action === "share") {
        return answerShare(note, method, body);
    }

    if (method === "DELETE") {
        notes.delete(id);
        trash.set(id, note);

        return new Response(null, { status: 204 });
    }

    if (action === "text" && body!.version !== note.version) {
        return problem(409, "NOTE_CHANGED");
    }

    if (method === "PATCH") {
        const version = note.version + (action === "text" ? 1 : 0);
        notes.set(id, { ...note, ...body, version });
    }

    return Response.json(notes.get(id));
}

/** The link to a note. The real backend also has the limits and the end. */
function answerShare(note: Note, method: string, body: Request["body"]) {
    if (method === "POST" && note.share) {
        return problem(409, "NOTE_ALREADY_SHARED");
    }

    const share: Note["share"] =
        method === "DELETE"
            ? null
            : {
                  ...someShare,
                  ...note.share,
                  name: body?.name ?? null,
                  status: body?.turnedOff ? "TURNED_OFF" : "ACTIVE",
              };
    backend.notes.set(note.id, { ...note, share });

    return share
        ? Response.json(share, { status: method === "POST" ? 201 : 200 })
        : new Response(null, { status: 204 });
}

const problem = (status: number, code: string) =>
    Response.json({ code, detail: `Problem: ${code}` }, { status });

/** Opens the page as Asha. */
export function renderNotes(address: string) {
    window.history.replaceState(null, "", address);

    render(
        <LoginWatcher account={asha}>
            <NotesScreen />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
}

/** Opens the page, and waits for the note. */
export async function openNotes(address: string) {
    renderNotes(address);
    await noteText();

    return userEvent.setup();
}

export const noteText = () =>
    screen.findByRole("textbox", { name: "Text of the note" });

export const noteTitle = () => screen.getByRole("textbox", { name: "Title" });

/** A note in the list. */
export const noteRow = (name: string | RegExp) =>
    screen.findByRole("link", { name });

export const waitUntilSaved = () =>
    waitFor(() => expect(screen.getByText("Saved")).toBeVisible(), {
        timeout: 4000,
    });
