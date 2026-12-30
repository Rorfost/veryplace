import { render } from "@testing-library/react";
import { beforeEach, vi } from "vitest";
import { QueryProvider } from "@/components/query-provider";
import { Toaster } from "@/components/ui/toast";
import { LoginWatcher } from "@/features/account/session/login-watcher";
import type {
    BlockedPerson,
    PersonWithAccess,
    ThingAccess,
    ThingOfSomebody,
} from "@/features/access/queries";
import { asha } from "./asha";
import { emptyProfile, nothingShared } from "./no-access";

type Request = {
    method: string;
    path: string;
    headers: Headers;
    body?: {
        username?: string;
        email?: string;
        right?: "VIEW" | "EDIT";
        canBeCopied?: boolean;
    };
};

export const mia = { name: "Mia", username: "mia_k", photoUrl: null };

/** What somebody can do with a thing of Mia. */
export const fromMia = (right: "VIEW" | "EDIT") => ({
    right,
    owner: mia,
    canSaveCopy: true,
});

/** A small backend for people and access. */
export const backend = {
    access: {} as ThingAccess,
    /** Who left the list, because Undo brings them back. */
    removed: [] as PersonWithAccess[],
    sharedWithMe: [] as ThingOfSomebody[],
    left: [] as ThingOfSomebody[],
    blocked: [] as BlockedPerson[],
    sharedByMe: nothingShared,
    /** The answer to a visitor who wants to edit. */
    joined: { status: 200, body: {} as object },
    requests: [] as Request[],
};

export const personOf = (
    id: string,
    details: Partial<PersonWithAccess> = {},
): PersonWithAccess => ({
    id,
    person: { name: id, username: id.toLowerCase(), photoUrl: null },
    email: null,
    right: "VIEW",
    cameWithLink: false,
    givenAt: "2027-01-03T10:00:00Z",
    ...details,
});

export const sharedThingOf = (
    id: string,
    details: Partial<ThingOfSomebody> = {},
): ThingOfSomebody => ({
    id,
    kind: "COLLECTION",
    itemId: `item-${id}`,
    name: id,
    owner: mia,
    right: "VIEW",
    isNew: false,
    sharedAt: "2027-01-03T10:00:00Z",
    ...details,
});

/** Call it at the top of a test file. */
export function installAccessApp() {
    beforeEach(() => {
        Object.assign(backend, {
            access: {
                people: [],
                isClosed: false,
                canBeCopied: true,
                through: [],
            },
            removed: [],
            sharedWithMe: [],
            left: [],
            blocked: [],
            sharedByMe: nothingShared,
            joined: { status: 200, body: {} },
            requests: [],
        });
        document.cookie = "XSRF-TOKEN=token; path=/";

        vi.stubGlobal(
            "fetch",
            vi.fn(async (address: string, options: RequestInit) => {
                const request = {
                    method: options.method ?? "GET",
                    path: new URL(address, "http://localhost").pathname.replace(
                        "/api/v1",
                        "",
                    ),
                    headers: new Headers(options.headers),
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

const noContent = () => new Response(null, { status: 204 });

function answer(request: Request) {
    const [, start, id, action] = request.path.split("/");

    switch (start) {
        case "access":
            return answerPeople(request);
        case "shared-with-me":
            return answerSharedWithMe(request.method, id, action);
        case "shared-by-me":
            return answerSharedByMe(request);
        case "blocked-people":
            backend.blocked = backend.blocked.filter(
                (blocked) => blocked.id !== id,
            );

            return request.method === "GET"
                ? Response.json({ people: backend.blocked })
                : noContent();
        case "my-profile":
            return Response.json(emptyProfile);
        case "content-reports":
            return new Response(null, { status: 201 });
        case "joined-things":
            return Response.json(backend.joined.body, {
                status: backend.joined.status,
            });
        default:
            return Response.json({ items: [] });
    }
}

function answerPeople({ method, path, body }: Request) {
    const [, , , , part, personId, action] = path.split("/");
    const { access } = backend;

    if (method === "PATCH" && !part) {
        access.canBeCopied = body!.canBeCopied!;

        return noContent();
    }

    if (part !== "people") {
        return Response.json(access);
    }

    const person = access.people.find(({ id }) => id === personId);

    if (action === "restore") {
        access.people = [...access.people, ...backend.removed];
        backend.removed = [];
    } else if (method === "DELETE") {
        access.people = access.people.filter(({ id }) => id !== personId);
        backend.removed = [person!];
    } else if (method === "PATCH") {
        person!.right = body!.right!;
    } else if (body!.username === "nobody") {
        return Response.json(
            {
                code: "USERNAME_NOT_FOUND",
                detail: "Nobody has this username.",
            },
            { status: 404 },
        );
    } else {
        const { username, email = null, right } = body!;
        access.people = [
            ...access.people,
            personOf(username ?? email!, {
                right,
                email,
                ...(email && { person: null }),
            }),
        ];
    }

    return noContent();
}

function answerSharedWithMe(method: string, id?: string, action?: string) {
    if (id === "new") {
        return Response.json({
            count: backend.sharedWithMe.filter(({ isNew }) => isNew).length,
        });
    }

    if (!id) {
        return Response.json({ items: backend.sharedWithMe, nextCursor: null });
    }

    const thing = backend.sharedWithMe.find((thing) => thing.id === id);

    if (action === "restore") {
        backend.sharedWithMe = [...backend.sharedWithMe, ...backend.left];
        backend.left = [];

        return noContent();
    }

    backend.sharedWithMe = backend.sharedWithMe.filter(
        (thing) => thing.id !== id,
    );

    if (action === "block") {
        backend.blocked = [{ id: "block-1", person: thing!.owner }];
    } else if (method === "DELETE") {
        backend.left = [thing!];
    }

    return noContent();
}

function answerSharedByMe({ method, path }: Request) {
    const itemId = path.split("/")[3];

    if (!itemId) {
        return Response.json(backend.sharedByMe);
    }

    backend.sharedByMe = {
        ...backend.sharedByMe,
        items: backend.sharedByMe.items.map((item) =>
            item.itemId === itemId
                ? { ...item, isClosed: method === "PUT" }
                : item,
        ),
    };

    return noContent();
}

export function openAccessPage(page: React.ReactNode) {
    render(
        <LoginWatcher account={asha}>
            {page}
            <Toaster />
        </LoginWatcher>,
        { wrapper: QueryProvider },
    );
}
