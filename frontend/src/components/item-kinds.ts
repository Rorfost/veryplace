import {
    BookmarkIcon,
    CircleCheckIcon,
    FileTextIcon,
    FolderIcon,
    LayersIcon,
    LinkIcon,
    LockIcon,
    type LucideIcon,
    TextInitialIcon,
    VoteIcon,
} from "lucide-react";

/** The things that a user can save or share. */
export type ItemKind =
    | "collection"
    | "note"
    | "task"
    | "bookmark"
    | "file"
    | "link"
    | "text"
    | "secret"
    | "vote";

/** Each kind has one icon, and it is the same everywhere. A new kind of thing starts here. */
export const itemIcons: Record<ItemKind, LucideIcon> = {
    collection: LayersIcon,
    note: FileTextIcon,
    task: CircleCheckIcon,
    bookmark: BookmarkIcon,
    file: FolderIcon,
    link: LinkIcon,
    text: TextInitialIcon,
    secret: LockIcon,
    vote: VoteIcon,
};

/** The API writes a kind in capital letters. */
export const toItemKind = (kind: Uppercase<ItemKind>) =>
    kind.toLowerCase() as ItemKind;

/** Such as "Note", for the start of a sentence. */
export const nameOfKind = (kind: ItemKind) =>
    kind.charAt(0).toUpperCase() + kind.slice(1);

/** Where the user finds an item. A bookmark and a secret have no page of their own. */
export function addressOf(kind: ItemKind, id: string) {
    return kind === "bookmark" || kind === "secret"
        ? `/${kind}s`
        : `/${kind}s/${id}`;
}
