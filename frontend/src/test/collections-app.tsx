import { render } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import type { ThingAccess, useOthers } from "@/features/access/queries";
import type { CoverPattern } from "@/features/collections/look/cover-pattern";
import type { HistoryEntry } from "@/features/collections/owner-page/history";
import type {
    Collection,
    PlacedThing,
    ThingReference,
} from "@/features/collections/queries";
import type { Comment } from "@/features/comments/queries";
import { UploadsProvider } from "@/features/files/upload/uploads-provider";
import type { FoundItem } from "@/features/search/queries";
import type { ReadyStart } from "@/features/collections/ready-starts/use-ready-starts";
import { answerWithoutAccess } from "./no-access";
import { asha } from "./asha";
import { someShare } from "./some-file";
import { toAnOwnThing } from "@/features/access/own-thing";

type Request = {
    method: string;
    path: string;
    query: URLSearchParams;
    body?: {
        id?: string;
        name?: string;
        description?: string | null;
        things?: ThingReference[];
        afterPlaceId?: string | null;
        words?: string;
        text?: string;
        url?: string;
        title?: string;
        done?: boolean;
        showsOwner?: boolean;
        hasSteps?: boolean;
        sectionId?: string | null;
        afterSectionId?: string | null;
        isPrivate?: boolean;
        placeIds?: string[];
        isTicked?: boolean;
        coverPattern?: CoverPattern | null;
        look?: Collection["look"];
    };
};

export const thingOf = (
    kind: PlacedThing["kind"],
    id: string,
    details: Partial<PlacedThing> = {},
): PlacedThing => ({
    placeId: `place-${id}`,
    kind,
    id,
    name: null,
    text: null,
    url: null,
    file: null,
    task: null,
    sectionId: null,
    isPrivate: false,
    hiddenBecause: null,
    addedBy: null,
    addedByName: null,
    newsAt: null,
    ...details,
});

const collectionOf = (
    id: string,
    name: string,
    things: PlacedThing[] = [],
): Collection => ({
    id,
    access: toAnOwnThing,
    name,
    description: null,
    createdAt: "2027-01-01T10:00:00Z",
    changedAt: "2027-01-01T10:00:00Z",
    showsOwner: false,
    hasSteps: false,
    share: null,
    sections: [],
    things,
    tickedPlaceIds: [],
    waiting: 0,
    look: "LIST",
    cover: null,
    followers: 0,
    isFollowing: false,
});

/** A comment of the user. */
export const commentOf = (
    id: string,
    text: string,
    details: Partial<Comment> = {},
): Comment => ({
    id,
    text,
    writtenAt: "2027-01-01T10:00:00Z",
    isMine: true,
    canDelete: true,
    person: null,
    ...details,
});

type Others = NonNullable<ReturnType<typeof useOthers>["data"]>;

const nobody: ThingAccess = {
    people: [],
    isClosed: false,
    canBeCopied: true,
    through: [],
};

const tripToStartWith: ReadyStart = {
    id: "TRIP",
    name: "Trip",
    description: "Tickets and plans.",
    parts: [
        { title: null, things: [{ kind: "NOTE", name: "Day by day" }] },
        {
            title: "Before we go",
            things: [{ kind: "TASK", name: "Book the tickets" }],
        },
    ],
};

/** A small backend for collections. */
export const backend = {
    collections: [] as Collection[],
    trash: [] as Collection[],
    /** What somebody took out, and where it was. */
    takenOut: [] as { thing: PlacedThing; index: number }[],
    history: [] as HistoryEntry[],
    /** The comments of every collection. */
    comments: [] as Comment[],
    /** Who can open every collection of the user. */
    access: nobody,
    others: undefined as Others | undefined,
    /** Everything that the user has, also outside of a collection. */
    things: [] as PlacedThing[],
    requests: [] as Request[],
    /** Every change fails, such as during a problem on our side. */
    isBroken: false,
    /** Every website is a bookmark already. */
    hasAllBookmarks: false,
};

/** "Goa" has a note, a file and a website, and "Home" is empty. Call it at the top of a test file. */
export function installCollectionsApp() {
    beforeEach(() => {
        const note = thingOf("NOTE", "n1", { name: "Plan", text: "Day one" });
        const file = thingOf("FILE", "f1", {
            name: "Ticket.pdf",
            file: { contentType: "application/pdf", sizeBytes: 2048 },
        });
        const website = thingOf("BOOKMARK", "b1", {
            name: "Trains",
            url: "https://trains.example/goa",
        });
        const task = thingOf("TASK", "t1", {
            name: "Pack",
            task: { isDone: false, dueDate: null, dueTime: null },
        });

        Object.assign(backend, {
            collections: [
                collectionOf("goa", "Goa", [note, file, website]),
                collectionOf("home", "Home"),
            ],
            trash: [],
            takenOut: [],
            history: [],
            comments: [],
            access: nobody,
            others: undefined,
            things: [note, file, website, task],
            requests: [],
            isBroken: false,
            hasAllBookmarks: false,
        });
        document.cookie = "XSRF-TOKEN=token; path=/";

        vi.stubGlobal(
            "fetch",
            vi.fn(async (address: string, options: RequestInit) => {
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

                return (
                    answerAccess(request) ??
                    answerWithoutAccess(request.path) ??
                    answer(request)
                );
            }),
        );
    });
}

const noContent = () => new Response(null, { status: 204 });

/** The switch "Close for everybody else", and the people of a collection. */
function answerAccess({ method, path }: Request) {
    const [, start, , , part, personId] = path.split("/");

    if (start === "shared-by-me") {
        backend.access = { ...backend.access, isClosed: method === "PUT" };

        return noContent();
    }

    if (start !== "access") {
        return undefined;
    }

    if (part === "others") {
        return Response.json(backend.others);
    }

    if (method === "DELETE") {
        const people = backend.access.people.filter(
            ({ id }) => id !== personId,
        );
        backend.access = { ...backend.access, people };

        return noContent();
    }

    return Response.json(backend.access);
}

const problem = (status: number, code: string) =>
    Response.json({ code, detail: `Problem: ${code}` }, { status });

function answer(request: Request) {
    const { method, path, query, body } = request;

    if (path === "/collection-places") {
        return Response.json({
            items: backend.collections.flatMap(({ id, things }) =>
                things
                    .filter((thing) => thing.id === query.get("thingId"))
                    .map(({ placeId, isPrivate }) => ({
                        placeId,
                        collectionId: id,
                        isPrivate,
                    })),
            ),
        });
    }

    if (path === "/ready-starts") {
        return method === "GET"
            ? Response.json({ starts: [tripToStartWith] })
            : Response.json({ id: "new-trip" }, { status: 201 });
    }

    if (path === "/search") {
        return Response.json({
            collections: [],
            items: search(body!.words!),
            nextCursor: null,
        });
    }

    if (backend.isBroken && method !== "GET") {
        return problem(500, "INTERNAL_SERVER_ERROR");
    }

    if (path === "/tasks") {
        const task = thingOf("TASK", "new-task", {
            name: body!.title,
            task: { isDone: false, dueDate: null, dueTime: null },
        });
        makeIn(query.get("collectionId"), task);

        return Response.json({ id: task.id, title: task.name });
    }

    if (path === "/bookmarks" && method === "POST") {
        makeIn(
            query.get("collectionId"),
            thingOf("BOOKMARK", body!.url!, { name: body!.url }),
        );

        return Response.json({
            bookmark: { id: body!.url },
            isNew: !backend.hasAllBookmarks,
        });
    }

    if (path === "/notes" && method === "POST") {
        makeIn(query.get("collectionId"), thingOf("NOTE", body!.id!));

        return Response.json({ id: body!.id }, { status: 201 });
    }

    if (path.startsWith("/collection-comments/")) {
        backend.comments = backend.comments.filter(
            ({ id }) => !path.endsWith(`/${id}`),
        );

        return noContent();
    }

    if (method === "DELETE" && !path.startsWith("/collections")) {
        return noContent();
    }

    if (path.startsWith("/collections")) {
        return answerCollections(request);
    }

    return Response.json({ items: [], nextCursor: null });
}

/** A new thing can go directly into a collection. */
function makeIn(collectionId: string | null, thing: PlacedThing) {
    backend.things.push(thing);
    backend.collections
        .find(({ id }) => id === collectionId)
        ?.things.push(thing);
}

function answerCollections({ method, path, body }: Request) {
    const [, , id, part, placeId, action] = path.split("/");

    if (!id && method === "GET") {
        return Response.json({ items: backend.collections.map(toPreview) });
    }

    if (!id) {
        if (backend.collections.some(({ name }) => name === body!.name)) {
            return problem(409, "COLLECTION_NAME_TAKEN");
        }

        const collection = collectionOf(`new-${body!.name}`, body!.name!);
        backend.collections = [collection, ...backend.collections];

        return Response.json(collection, { status: 201 });
    }

    if (part === "follow") {
        backend.collections.find((other) => other.id === id)!.isFollowing =
            method === "PUT";

        return noContent();
    }

    if (part === "comments") {
        const comments = backend.comments;

        if (method === "POST") {
            const comment = commentOf(`c${comments.length}`, body!.text!);
            backend.comments = [comment, ...comments];

            return Response.json(comment, { status: 201 });
        }

        return Response.json({
            comments,
            total: comments.length,
            nextCursor: null,
        });
    }

    if (part === "publication") {
        return Response.json({
            isPublished: false,
            missing: ["LINK"],
            thanks: 0,
            saves: 0,
        });
    }

    if (part === "restore") {
        backend.collections = [...backend.trash, ...backend.collections];
        backend.trash = [];

        return Response.json(backend.collections[0]);
    }

    const collection = backend.collections.find(
        (collection) => collection.id === id,
    );

    if (!collection) {
        return problem(404, "COLLECTION_NOT_FOUND");
    }

    if (part === "share") {
        collection.share = method === "DELETE" ? null : { ...someShare };

        return method === "DELETE"
            ? noContent()
            : Response.json(collection.share);
    }

    if (part === "sections") {
        return changeSections(collection, method, placeId, body);
    }

    if (part === "ticks") {
        collection.tickedPlaceIds = [
            ...collection.tickedPlaceIds.filter(
                (id) => !body!.placeIds!.includes(id),
            ),
            ...(body!.isTicked ? body!.placeIds! : []),
        ];

        return noContent();
    }

    if (part === "history") {
        return Response.json({
            items: backend.history,
            daysKept: 90,
            nextCursor: null,
        });
    }

    // Everything that one person added.
    if (part === "people") {
        collection.things = collection.things.filter(({ addedBy }) => !addedBy);

        return noContent();
    }

    if (action === "put-back") {
        const { thing, index } = backend.takenOut.pop()!;
        collection.things = collection.things.toSpliced(index, 0, thing);

        return noContent();
    }

    if (part === "things") {
        changeThings(collection, method, placeId, body);

        return noContent();
    }

    if (method === "DELETE") {
        backend.trash = [collection];
        backend.collections = backend.collections.filter(
            (other) => other !== collection,
        );

        return noContent();
    }

    if (body && "coverPattern" in body) {
        const pattern = body.coverPattern ?? null;
        collection.cover = pattern && { pattern, pictureAddress: null };

        return Response.json(collection);
    }

    return Response.json(Object.assign(collection, body));
}

function changeThings(
    collection: Collection,
    method: string,
    placeId: string,
    body: Request["body"],
) {
    if (method === "POST") {
        const isNew = ({ id }: ThingReference) =>
            collection.things.every((thing) => thing.id !== id);

        collection.things = [
            ...collection.things,
            ...body!.things!.filter(isNew).map(({ kind, id }) => ({
                ...(backend.things.find((thing) => thing.id === id) ??
                    thingOf(kind, id)),
                placeId: `place-${id}-${backend.requests.length}`,
            })),
        ];

        return;
    }

    const thing = collection.things.find((thing) => thing.placeId === placeId)!;
    const others = collection.things.filter((other) => other !== thing);

    if (method === "DELETE") {
        const index = collection.things.indexOf(thing);
        backend.takenOut.push({ thing, index });
    }

    if (method === "PATCH" && body!.isPrivate !== undefined) {
        thing.isPrivate = body!.isPrivate;

        return;
    }

    if (method === "PATCH") {
        const after = others.find(
            (other) => other.placeId === body!.afterPlaceId,
        );
        const sectionId = after ? after.sectionId : (body!.sectionId ?? null);
        const start = after
            ? others.indexOf(after) + 1
            : others.findIndex((other) => other.sectionId === sectionId);
        others.splice(start < 0 ? others.length : start, 0, {
            ...thing,
            sectionId,
        });
    }

    collection.things = others;
}

function changeSections(
    collection: Collection,
    method: string,
    sectionId: string,
    body: Request["body"],
) {
    const { sections } = collection;

    if (method === "POST") {
        const section = { id: `section-${body!.title}`, title: body!.title! };
        sections.push(section);

        return Response.json(section, { status: 201 });
    }

    const section = sections.find(({ id }) => id === sectionId)!;
    const others = sections.filter((other) => other !== section);

    if (method === "DELETE") {
        collection.sections = others;
        collection.things = collection.things.map((thing) =>
            thing.sectionId === sectionId
                ? { ...thing, sectionId: null }
                : thing,
        );
    } else if (body!.title) {
        section.title = body!.title;
    } else {
        const after = others.findIndex(({ id }) => id === body!.afterSectionId);
        collection.sections = others.toSpliced(after + 1, 0, section);
    }

    return noContent();
}

const toPreview = ({ things, share, ...collection }: Collection) => ({
    ...collection,
    isShared: share?.status === "ACTIVE",
    things: [...new Set(things.map(({ kind }) => kind))].map((kind) => ({
        kind,
        count: things.filter((thing) => thing.kind === kind).length,
    })),
});

const search = (words: string): FoundItem[] =>
    backend.things
        .filter(({ name }) => name?.toLowerCase().includes(words.toLowerCase()))
        .map(
            ({ kind, id, name, url }) =>
                ({
                    kind,
                    id,
                    name,
                    url,
                    found: null,
                    owner: null,
                    savedAt: "2027-01-01T10:00:00Z",
                }) satisfies FoundItem,
        );

/** Shows a page, or a part of one. */
export function openPage(page: React.ReactNode, address = "/collections") {
    window.history.replaceState(null, "", address);

    render(
        <LoginWatcher account={asha}>
            <UploadsProvider>
                {page}
                <Toaster />
            </UploadsProvider>
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

/** The names in a collection, in their order. */
export const namesIn = (collectionId: string) =>
    backend.collections
        .find(({ id }) => id === collectionId)
        ?.things.map(({ name }) => name);
