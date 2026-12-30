import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import { BookmarksScreen } from "@/features/bookmarks/bookmarks-screen";
import type { Bookmark } from "@/features/bookmarks/queries";
import type { Group } from "@/features/groups/group-kinds";
import type { Link } from "@/features/sharing/links/queries";
import { answerWithoutAccess } from "./no-access";
import { asha } from "./asha";
import {
    answerCollections,
    collections,
    isInCollection,
    putIntoCollection,
} from "./some-collections";
import { someLink } from "./some-link";
import { toAnOwnThing } from "@/features/access/own-thing";

type Request = {
    method: string;
    path: string;
    query: URLSearchParams;
    body?: Partial<Bookmark> & {
        name?: string;
        targetUrl?: string;
        turnedOff?: boolean;
    };
};

/** A small backend for bookmarks and tags. */
export const backend = {
    bookmarks: [] as Bookmark[],
    trash: [] as Bookmark[],
    tags: [] as Group[],
    links: [] as Link[],
    requests: [] as Request[],
    /** Every change fails, such as during a problem on our side. */
    isBroken: false,
};

export const bookmarkOf = (
    id: string,
    url: string,
    details: Partial<Bookmark> = {},
): Bookmark => ({
    id,
    access: toAnOwnThing,
    url,
    title: null,
    description: null,
    lookingUp: false,
    collectionIds: [],
    tagIds: [],
    createdAt: "2027-01-01T10:00:00Z",
    ...details,
});

/** Two bookmarks are there. Call it at the top of a test file. */
export function installBookmarksApp() {
    beforeEach(() => {
        Object.assign(backend, {
            bookmarks: [
                bookmarkOf("b1", "https://www.trains.example/goa", {
                    title: "Trains to Goa",
                    description: "Every train, every day",
                    collectionIds: ["trips"],
                    tagIds: ["sea"],
                }),
                bookmarkOf("b2", "https://news.example/"),
            ],
            trash: [],
            tags: [{ id: "sea", name: "sea" }],
            links: [],
            requests: [],
            isBroken: false,
        });
        collections.items = [
            {
                id: "trips",
                name: "Trips",
                things: [{ kind: "BOOKMARK", id: "b1" }],
            },
        ];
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

function answer(request: Request) {
    const { method, path, query, body } = request;
    const [, , id, action] = path.split("/");

    if (path === "/tags") {
        return Response.json({ items: backend.tags });
    }

    if (backend.isBroken && method !== "GET") {
        return problem(500, "INTERNAL_ERROR");
    }

    const aboutCollections = answerCollections(request);

    if (aboutCollections) {
        return aboutCollections;
    }

    if (path.startsWith("/links")) {
        return answerLinks(request);
    }

    if (path === "/bookmarks" && method === "GET") {
        const tag = query.get("tagId");

        return Response.json({
            items: backend.bookmarks
                .filter(({ id }) => isInCollection(id, query))
                .filter(({ tagIds }) => !tag || tagIds.includes(tag)),
            nextCursor: null,
        });
    }

    if (path === "/bookmarks") {
        return save(body!, query);
    }

    if (action === "restore") {
        backend.bookmarks = [...backend.trash, ...backend.bookmarks];

        return Response.json(backend.bookmarks[0]);
    }

    const bookmark = backend.bookmarks.find((bookmark) => bookmark.id === id)!;

    if (method === "DELETE") {
        backend.trash = [bookmark];
        backend.bookmarks = backend.bookmarks.filter(
            (other) => other !== bookmark,
        );

        return new Response(null, { status: 204 });
    }

    if (
        backend.bookmarks.some(
            (other) => other !== bookmark && other.url === body!.url,
        )
    ) {
        return problem(409, "BOOKMARK_EXISTS");
    }

    return Response.json(Object.assign(bookmark, body));
}

function answerLinks({ method, query, body }: Request) {
    if (method === "GET") {
        const target = query.get("targetUrl");

        return Response.json({
            items: backend.links.filter(
                ({ targetUrl }) => targetUrl === target,
            ),
            nextCursor: null,
        });
    }

    // The tests change only one link.
    const link: Link = {
        ...(backend.links[0] ?? someLink),
        ...(body?.targetUrl && { targetUrl: body.targetUrl }),
        status: body?.turnedOff ? "TURNED_OFF" : "ACTIVE",
    };
    backend.links = [link];

    return Response.json(link, { status: method === "POST" ? 201 : 200 });
}

function save({ url, tagIds = [] }: Partial<Bookmark>, query: URLSearchParams) {
    if (!url!.includes(".")) {
        return problem(400, "INVALID_BOOKMARK_ADDRESS");
    }

    const address = `https://${url!.trim()}/`;
    const old = backend.bookmarks.find(({ url }) => url === address);

    if (old) {
        return Response.json({ bookmark: old, isNew: false });
    }

    const bookmark = bookmarkOf(`new-${url}`, address, {
        tagIds,
        lookingUp: true,
    });
    backend.bookmarks = [bookmark, ...backend.bookmarks];
    putIntoCollection({ kind: "BOOKMARK", id: bookmark.id }, query);

    return Response.json({ bookmark, isNew: true });
}

const problem = (status: number, code: string) =>
    Response.json({ code, detail: `Problem: ${code}` }, { status });

/** Opens the page. */
export function openBookmarks(address = "/bookmarks") {
    window.history.replaceState(null, "", address);

    render(
        <LoginWatcher account={asha}>
            <BookmarksScreen />
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );

    return userEvent.setup();
}

/** A bookmark in the list. */
export const bookmarkRow = (name: string | RegExp) =>
    screen.findByRole("link", { name });

export const changesOf = (bookmarkId: string) =>
    backend.requests
        .filter(({ method }) => method === "PATCH")
        .filter(({ path }) => path === `/bookmarks/${bookmarkId}`)
        .map(({ body }) => body);
