import { render } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import type {
    Collection,
    PlacedThing,
    ThingReference,
} from "@/features/collections/queries";
import { UploadsProvider } from "@/features/files/upload/uploads-provider";
import type { FoundItem } from "@/features/search/queries";
import { answerWithoutAccess } from "./no-access";
import { asha } from "./asha";
import { someShare } from "./some-file";
import { toAnOwnThing } from "@/features/access/own-thing";

type Request = {
    method: string;
    path: string;
    query: URLSearchParams;
    body?: {
        name?: string;
        description?: string | null;
        things?: ThingReference[];
        afterPlaceId?: string | null;
        words?: string;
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
});

/** A small backend for collections. */
export const backend = {
    collections: [] as Collection[],
    trash: [] as Collection[],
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

                return answerWithoutAccess(request.path) ?? answer(request);
            }),
        );
    });
}

const noContent = () => new Response(null, { status: 204 });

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
        backend.things.push(task);

        return Response.json({ id: task.id, title: task.name });
    }

    if (path === "/bookmarks" && method === "POST") {
        return Response.json({
            bookmark: { id: body!.url },
            isNew: !backend.hasAllBookmarks,
        });
    }

    if (method === "DELETE" && !path.startsWith("/collections")) {
        return noContent();
    }

    if (path.startsWith("/collections")) {
        return answerCollections(request);
    }

    return Response.json({ items: [], nextCursor: null });
}

function answerCollections({ method, path, body }: Request) {
    const [, , id, part, placeId] = path.split("/");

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
                // Something that comes back has a new place.
                placeId: `place-${id}-${backend.requests.length}`,
            })),
        ];

        return;
    }

    const thing = collection.things.find((thing) => thing.placeId === placeId)!;
    const others = collection.things.filter((other) => other !== thing);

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
