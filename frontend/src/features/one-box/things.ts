import type { ItemKind } from "@/components/item-kinds";
import { putInto } from "@/features/collections/mutations";
import type { ThingKind } from "@/features/collections/queries";
import type { NoteContent } from "@/features/notes/editor/note-content";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";

/** What the box makes from words and addresses. */
export type NewKind = Extract<ItemKind, "note" | "task" | "bookmark" | "link">;

export type AddedThing = {
    kind: NewKind;
    id: string;
    /** What the user typed. So it can become something else. */
    text: string;
    collectionId?: string;
    /** False for a website that the user had already. */
    isNew: boolean;
};

/** The same limit as in the backend. */
const MAX_TASK_TITLE = 200;

type Saved = { id: string; isNew?: boolean };

const saveAs: Record<NewKind, (text: string) => Promise<Saved>> = {
    note: async (text) => {
        const id = crypto.randomUUID();
        await api.post("/notes", { id, content: toNoteContent(text) });

        return { id };
    },

    task: (text) => {
        const [firstLine] = text.split("\n");
        const title = firstLine.slice(0, MAX_TASK_TITLE).trim();
        const rest = text.slice(title.length).trim();

        return api.post("/tasks", { title, description: rest || undefined });
    },

    bookmark: async (text) => {
        const { bookmark, isNew } = await api.post("/bookmarks", { url: text });

        return { id: bookmark.id, isNew };
    },

    link: (text) => api.post("/links", { targetUrl: text }),
};

/** @param collectionId without one, it goes only into the list of its kind */
export async function addThing(
    kind: NewKind,
    text: string,
    collectionId?: string,
): Promise<AddedThing> {
    const { id, isNew = true } = await saveAs[kind](text);

    if (collectionId) {
        await putInto(collectionId, [
            { kind: kind.toUpperCase() as ThingKind, id },
        ]);
    }

    return { kind, id, text, collectionId, isNew };
}

/** Everything but a link goes to the trash, so nothing is lost by a wrong click. */
export function removeThing({ kind, id }: Pick<AddedThing, "kind" | "id">) {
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
