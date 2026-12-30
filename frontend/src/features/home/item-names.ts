import type { ItemKind } from "@/components/item-kinds";

export const itemNames: Record<ItemKind, string> = {
    collection: "Collection",
    note: "Note",
    task: "Task",
    bookmark: "Bookmark",
    file: "File",
    link: "Link",
    text: "Text",
    secret: "Secret",
    vote: "Vote",
};
