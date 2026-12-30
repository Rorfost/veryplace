type Request = {
    method: string;
    path: string;
    query: URLSearchParams;
    body?: unknown;
};

type SomeCollection = {
    id: string;
    name: string;
    things: { kind: string; id: string }[];
    /** The ID of the folder that it was before. */
    folderId?: string;
};

/** The collections of a test that is about something else, such as notes. */
export const collections = { items: [] as SomeCollection[] };

/** What is in the collection of a filter. Without a filter, everything is. */
export function isInCollection(thingId: string, query: URLSearchParams) {
    const collectionId = query.get("collectionId");
    const collection = collections.items.find(({ id }) => id === collectionId);

    return (
        !collectionId ||
        Boolean(collection?.things.some(({ id }) => id === thingId))
    );
}

/** Something new goes at once into the collection of its address, if there is one. */
export function putIntoCollection(
    thing: SomeCollection["things"][number],
    query: URLSearchParams,
) {
    collections.items
        .find(({ id }) => id === query.get("collectionId"))
        ?.things.push(thing);
}

/** Answers every request about collections, and nothing else. */
export function answerCollections({ method, path, query, body }: Request) {
    const [, start, id, part] = path.split("/");

    if (start === "collection-places") {
        const thingId = query.get("thingId");

        return Response.json({
            items: collections.items
                .filter(({ things }) => things.some(({ id }) => id === thingId))
                .map(({ id }) => ({
                    placeId: `${id}-${thingId}`,
                    collectionId: id,
                })),
        });
    }

    if (start !== "collections") {
        return undefined;
    }

    if (!id && method === "POST") {
        const { name } = body as { name: string };
        const collection = { id: `new-${name}`, name, things: [] };
        collections.items = [collection, ...collections.items];

        return Response.json(collection, { status: 201 });
    }

    if (!id) {
        return Response.json({
            items: collections.items.map((item) => ({ ...item, things: [] })),
        });
    }

    const collection = collections.items.find(
        (item) => item.id === id || item.folderId === id,
    );

    if (!collection) {
        return Response.json(
            { code: "COLLECTION_NOT_FOUND", detail: "It is not there." },
            { status: 404 },
        );
    }

    if (part === "things") {
        const { things } = body as Pick<SomeCollection, "things">;
        collection.things = [...collection.things, ...things];

        return new Response(null, { status: 204 });
    }

    return Response.json(collection);
}
