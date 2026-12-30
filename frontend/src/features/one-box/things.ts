import type { ItemKind } from "@/components/item-kinds";
import { putInto, takeOut } from "@/features/collections/mutations";
import type { ThingKind } from "@/features/collections/queries";
import type { NoteContent } from "@/features/notes/editor/note-content";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";

/** What the box makes from words and addresses. */
export type NewKind = Extract<ItemKind, "note" | "task" | "bookmark" | "link">;

/** Where new things go, next to the list of their kind. */
export type Target = {
    collectionId?: string;
    /** True for a collection of somebody else. Then everything new belongs to its owner. */
    isOthers?: boolean;
};

export type AddedThing = Target & {
    kind: NewKind;
    id: string;
    /** What the user typed. So it can become something else. */
    text: string;
    /** False for a website that the user had already. */
    isNew: boolean;
};

/** The same limit as in the backend. */
const MAX_TASK_TITLE = 200;

type Saved = { id: string; isNew?: boolean };

const saveAs: Record<
    NewKind,
    (text: string, collectionId?: string) => Promise<Saved>
> = {
    note: async (text, collectionId) => {
        const id = crypto.randomUUID();
        await api.post(
            "/notes",
            { id, content: toNoteContent(text) },
            { query: { collectionId } },
        );

        return { id };
    },

    task: (text, collectionId) => {
        const [firstLine] = text.split("\n");
        const title = firstLine.slice(0, MAX_TASK_TITLE).trim();
        const rest = text.slice(title.length).trim();

        return api.post(
            "/tasks",
            { title, description: rest || undefined },
            { query: { collectionId } },
        );
    },

    bookmark: async (text, collectionId) => {
        const { bookmark, isNew } = await api.post(
            "/bookmarks",
            { url: text },
            { query: { collectionId } },
        );

        return { id: bookmark.id, isNew };
    },

    link: async (text, collectionId) => {
        const { id } = await api.post("/links", { targetUrl: text });

        if (collectionId) {
            await putInto(collectionId, [{ kind: "LINK", id }]);
        }

        return { id };
    },
};

/** @param target without a collection, it goes only into the list of its kind */
export async function addThing(
    kind: NewKind,
    text: string,
    target: Target,
): Promise<AddedThing> {
    const { id, isNew = true } = await saveAs[kind](text, target.collectionId);

    return { ...target, kind, id, text, isNew };
}

export const toReference = ({ kind, id }: AddedThing) => ({
    kind: kind.toUpperCase() as ThingKind,
    id,
});

/** Everything but a link goes to the trash, so nothing is lost by a wrong click. */
export function removeThing(thing: AddedThing) {
    const { kind, id, collectionId, isOthers } = thing;

    // Only the owner can delete it.
    if (isOthers && collectionId) {
        return takeOut(collectionId, [toReference(thing)]);
    }

    switch (kind) {
        case "note":
            return api.delete(withIds("/notes/{noteId}", { noteId: id }));
        case "task":
            return api.delete(withIds("/tasks/{taskId}", { taskId: id }));
        case "bookmark":
            return api.delete(
                withIds("/bookmarks/{bookmarkId}", { bookmarkId: id }),
            );
        case "link":
            return api.delete(withIds("/links/{linkId}", { linkId: id }));
    }
}

/** Every line is one paragraph, as in the editor. */
export const toNoteContent = (text: string): NoteContent => ({
    type: "doc",
    content: text.split("\n").map((line) => ({
        type: "paragraph",
        ...(line.trim() && { content: [{ type: "text", text: line }] }),
    })),
});
