import {
    BookmarkIcon,
    CircleCheckIcon,
    FileTextIcon,
    FolderIcon,
    LinkIcon,
    LockIcon,
} from "lucide-react";
import type { ItemKind } from "./sample-data";

export const itemIcons = {
    note: FileTextIcon,
    task: CircleCheckIcon,
    bookmark: BookmarkIcon,
    file: FolderIcon,
    link: LinkIcon,
    secret: LockIcon,
} satisfies Record<ItemKind, React.ComponentType>;

export const itemNames: Record<ItemKind, string> = {
    note: "Note",
    task: "Task",
    bookmark: "Bookmark",
    file: "File",
    link: "Link",
    secret: "Secret",
};
