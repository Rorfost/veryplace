import {
    BookmarkIcon,
    CircleCheckIcon,
    FileTextIcon,
    FolderIcon,
    LinkIcon,
    LockIcon,
    type LucideIcon,
    TextInitialIcon,
} from "lucide-react";

/** The things that a user can save or share. */
export type ItemKind =
    "note" | "task" | "bookmark" | "file" | "link" | "text" | "secret";

/** Each kind has one icon, and it is the same everywhere. A new kind of thing starts here. */
export const itemIcons: Record<ItemKind, LucideIcon> = {
    note: FileTextIcon,
    task: CircleCheckIcon,
    bookmark: BookmarkIcon,
    file: FolderIcon,
    link: LinkIcon,
    text: TextInitialIcon,
    secret: LockIcon,
};
