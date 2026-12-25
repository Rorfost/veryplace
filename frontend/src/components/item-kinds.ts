import {
    BookmarkIcon,
    CircleCheckIcon,
    FileTextIcon,
    FolderIcon,
    LinkIcon,
    LockIcon,
    type LucideIcon,
} from "lucide-react";

/** The things that a user can save or share. */
export type ItemKind =
    "note" | "task" | "bookmark" | "file" | "link" | "secret";

/** Each kind has one icon, and it is the same everywhere. A new kind of thing starts here. */
export const itemIcons: Record<ItemKind, LucideIcon> = {
    note: FileTextIcon,
    task: CircleCheckIcon,
    bookmark: BookmarkIcon,
    file: FolderIcon,
    link: LinkIcon,
    secret: LockIcon,
};
