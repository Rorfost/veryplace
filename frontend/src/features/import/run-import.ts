import type { QueryClient } from "@tanstack/react-query";
import { putInto, reloadCollections } from "@/features/collections/mutations";
import type { ThingReference } from "@/features/collections/queries";
import { groupKinds } from "@/features/groups/group-kinds";
import { api, ApiError } from "@/lib/api-client";
import { DASHBOARD_KEY } from "@/lib/query-client";
import type { FoundBookmark } from "./read-bookmarks";
import type { FoundNote } from "./read-notes";

/** Everything that goes into one collection, or into none. */
export type ImportGroup = {
    name?: string;
    bookmarks: FoundBookmark[];
    notes: FoundNote[];
};

export type ImportResult = {
    saved: number;
    /** From an earlier import, for example. */
    known: number;
    /** What did not work, with the reason. */
    failed: { name: string; reason: string }[];
    /** Set when nothing works for now, such as after too many things. The rest is missing. */
    stoppedBy?: string;
};

/** The same limits as in the backend. */
const BOOKMARKS_AT_ONCE = 200;
const CHECKS_AT_ONCE = 1000;
const THINGS_IN_A_COLLECTION = 500;
const THINGS_AT_ONCE = 100;

/** Says for each address if the user has it already. */
export async function findKnown(urls: string[]) {
    const known = new Set<string>();

    for (const part of inParts(urls, CHECKS_AT_ONCE)) {
        const answer = await api.post("/bookmarks/import/check", {
            urls: part,
        });
        part.filter((_, index) => answer.known[index]).forEach((url) =>
            known.add(url),
        );
    }

    return known;
}

/**
 * First it saves all things, and then it puts them into their collections. A second import of the
 * same files saves nothing twice, so after a problem the user can start again.
 *
 * @param known addresses that the user has already
 */
export async function runImport(
    queryClient: QueryClient,
    groups: ImportGroup[],
    known: Set<string>,
    onProgress: (done: number) => void,
): Promise<ImportResult> {
    const run = new ImportRun(known, onProgress);

    try {
        await run.saveBookmarks(groups.flatMap(({ bookmarks }) => bookmarks));
        await run.saveNotes(groups.flatMap(({ notes }) => notes));
    } catch (error) {
        run.result.stoppedBy = (error as Error).message;
    }

    // Also after a problem, so what is saved is in its place.
    await run.putTogether(groups);

    void queryClient.invalidateQueries({ queryKey: DASHBOARD_KEY });
    void reloadCollections(queryClient);

    return run.result;
}

class ImportRun {
    readonly result: ImportResult = { saved: 0, known: 0, failed: [] };

    /** What each address and each note became. */
    private readonly saved = new Map<string, ThingReference>();
    private done = 0;

    constructor(
        private readonly known: Set<string>,
        private readonly onProgress: (done: number) => void,
    ) {}

    async saveBookmarks(bookmarks: FoundBookmark[]) {
        for (const part of inParts(bookmarks, BOOKMARKS_AT_ONCE)) {
            const { bookmarkIds } = await api.post("/bookmarks/import", {
                bookmarks: part,
            });

            part.forEach(({ url, title }, index) => {
                const id = bookmarkIds[index];

                if (!id) {
                    this.fail(title ?? url, "We cannot read this address.");
                } else {
                    this.saved.set(url, { kind: "BOOKMARK", id });
                    this.count(this.known.has(url));
                }
            });
            this.report(part.length);
        }
    }

    async saveNotes(notes: FoundNote[]) {
        for (const { id, title, content } of notes) {
            try {
                await api.post("/notes", { id, title, content });
                this.saved.set(id, { kind: "NOTE", id });
                this.count(false);
            } catch (error) {
                const { code, status, message } = error as ApiError;
                const nothingWorks =
                    status === 0 ||
                    status === 401 ||
                    status === 429 ||
                    status >= 500;

                if (nothingWorks) {
                    throw error;
                }

                if (code === "NOTE_EXISTS") {
                    this.count(true);
                } else {
                    this.fail(title ?? "Note", message);
                }
            }

            this.report(1);
        }
    }

    async putTogether(groups: ImportGroup[]) {
        for (const { name, bookmarks, notes } of groups) {
            const things = [
                ...bookmarks.map(({ url }) => this.saved.get(url)),
                ...notes.map(({ id }) => this.saved.get(id)),
            ].filter((thing) => thing !== undefined);

            if (!name || things.length === 0) {
                continue;
            }

            try {
                await fillCollections(name, things);
            } catch (error) {
                this.fail(
                    name,
                    `The things are saved, but not in a collection: ${(error as Error).message}`,
                );
            }
        }
    }

    private count(isKnown: boolean) {
        if (isKnown) {
            this.result.known++;
        } else {
            this.result.saved++;
        }
    }

    private fail(name: string, reason: string) {
        this.result.failed.push({ name, reason });
    }

    private report(count: number) {
        this.done += count;
        this.onProgress(this.done);
    }
}

/** Uses a collection with this name when there is one. A very large folder becomes more than one. */
async function fillCollections(name: string, things: ThingReference[]) {
    const collections = await groupKinds.collection.load();

    for (const [index, part] of inParts(
        things,
        THINGS_IN_A_COLLECTION,
    ).entries()) {
        const partName = index === 0 ? name : `${name} ${index + 1}`;
        const old = collections.find(
            (collection) =>
                collection.name.toLowerCase() === partName.toLowerCase(),
        );
        const { id } = old ?? (await groupKinds.collection.create(partName));

        for (const things of inParts(part, THINGS_AT_ONCE)) {
            await putInto(id, things);
        }
    }
}

function inParts<Thing>(things: Thing[], size: number) {
    return Array.from({ length: Math.ceil(things.length / size) }, (_, index) =>
        things.slice(index * size, (index + 1) * size),
    );
}
