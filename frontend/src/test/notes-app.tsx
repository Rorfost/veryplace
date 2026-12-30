import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeAll, beforeEach, expect, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import type { Group } from "@/features/groups/group-kinds";
import { NotesScreen } from "@/features/notes/notes-screen";
import type { NoteContent } from "@/features/notes/editor/note-content";
import type { Note } from "@/features/notes/queries";
import type { OldVersion } from "@/features/notes/versions/use-old-versions";
import { answerWithoutAccess } from "./no-access";
import { asha } from "./asha";
import {
    answerCollections,
    collections,
    isInCollection,
    putIntoCollection,
} from "./some-collections";
import { someShare } from "./some-file";
import { installTextLayout } from "./text-layout";
import { toAnOwnThing } from "@/features/access/own-thing";

type Request = {
    method: string;
    path: string;
    query: URLSearchParams;
    body?: Partial<Note> & { name?: string | null; turnedOff?: boolean };
};

/** A small backend for notes and tags, with the same rules for the version. */
export const backend = {
    notes: new Map<string, Note>(),
    trash: new Map<string, Note>(),
    tags: [] as Group[],
    requests: [] as Request[],
    isOffline: false,
    versions: [] as (OldVersion & { content: NoteContent })[],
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
    access: toAnOwnThing,
    title,
    content: words(text),
    tagIds: [],
    pinned: false,
    share: null,
    version: 1,
    createdAt: "2027-01-01T10:00:00Z",
    changedAt: "2027-01-01T10:00:00Z",
    isWrittenByMe: true,
    writtenBy: null,
});

/** Two notes are there, and no collection and no tag. Call it at the top of a test file. */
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
        collections.items = [];
        backend.tags = [];
        backend.requests = [];
        backend.isOffline = false;
        backend.versions = [];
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

                return answerWithoutAccess(request.path) ?? answer(request);
            }),
        );
    });
}

function answer(request: Request) {
    return (
        answerCollections(request) ??
        (request.path.startsWith("/tags")
            ? answerTags(request)
            : answerNotes(request))
    );
}

function answerTags({ method, path, body }: Request) {
    const id = path.split("/")[2];
    const name = body?.name ?? "";

    if (method === "GET") {
        return Response.json({ items: backend.tags });
    }

    if (method === "DELETE") {
        backend.tags = backend.tags.filter((tag) => tag.id !== id);

        return new Response(null, { status: 204 });
    }

    if (backend.tags.some((tag) => tag.name === name)) {
        return problem(409, "TAG_NAME_TAKEN");
    }

    const tag = { id: id ?? `tag-${name}`, name };
    backend.tags = [...backend.tags.filter((tag) => tag.id !== id), tag];

    return Response.json(tag);
}

function answerVersions(
    note: Note,
    method: string,
    versionId?: string,
    action?: string,
) {
    const old = backend.versions.find(({ id }) => id === versionId);

    if (action === "restore") {
        const { title, content } = old!;
        const back = { ...note, title, content, version: note.version + 1 };
        backend.notes.set(note.id, back);

        return Response.json(back);
    }

    if (method === "DELETE") {
        backend.versions = versionId
            ? backend.versions.filter((version) => version !== old)
            : [];

        return new Response(null, { status: 204 });
    }

    return Response.json(old ?? { items: backend.versions, daysKept: 30 });
}

function answerNotes({ method, path, query, body }: Request) {
    const { notes, trash } = backend;
    const [, , id, action, versionId, versionAction] = path.split("/");
    const note = notes.get(id);

    if (action === "versions" && note) {
        return answerVersions(note, method, versionId, versionAction);
    }

    if (path === "/notes" && method === "GET") {
        const tag = query.get("tagId");
        const search = query.get("search")?.toLowerCase() ?? "";

        const items = [...notes.values()]
            .filter(({ id }) => isInCollection(id, query))
            .filter(({ tagIds }) => !tag || tagIds.includes(tag))
            .map(({ content, share, ...note }) => ({
                ...note,
                isShared: share?.status === "ACTIVE",
                preview: content.content?.[0].content?.[0].text ?? "",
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
        putIntoCollection({ kind: "NOTE", id: created.id }, query);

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
