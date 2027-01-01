import type { ItemKind } from "@/components/item-kinds";

export type SaveKind = Extract<ItemKind, "note" | "task" | "bookmark" | "file">;

type SaveKindDetails = {
    kind: SaveKind;
    title: string;
    text: string;
    /** The question above the input, and what stands in it at the start. */
    label: string;
    example: string;
};

export const saveKinds: SaveKindDetails[] = [
    {
        kind: "note",
        title: "Notes",
        text: "Write it down. It saves while you type.",
        label: "What is on your mind?",
        example: "Gift ideas for Mum",
    },
    {
        kind: "task",
        title: "Tasks",
        text: "Set a date and a reminder, and we email you in time.",
        label: "What do you need to do?",
        example: "Record the podcast",
    },
    {
        kind: "bookmark",
        title: "Bookmarks",
        text: "Paste a link. The title fills itself in.",
        label: "Which page do you want to keep?",
        example: "kitchen.example/dosa-batter",
    },
    {
        kind: "file",
        title: "Files",
        text: "Up to 20 MB each, and always with you.",
        label: "Which file do you want to keep?",
        example: "mum-60th-invite.pdf",
    },
];

/** What the real app reads from the example page. */
export function toTitle(kind: SaveKind, text: string) {
    return kind === "bookmark" && text === "kitchen.example/dosa-batter"
        ? "The best dosa batter, step by step"
        : text;
}
