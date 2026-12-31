import {
    BookmarkIcon,
    CircleCheckIcon,
    FileTextIcon,
    FolderIcon,
    HouseIcon,
    LinkIcon,
    SearchIcon,
} from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { CollectionView } from "./collection-view";
import { BookmarksView, FilesView, SharedView } from "./list-views";
import { NotesView } from "./notes-view";
import { SearchView } from "./search-view";
import { TasksView } from "./tasks-view";
import { TodayView } from "./today-view";

/** The parts of the app in the preview. */
export const appViews = {
    today: { label: "Home", icon: HouseIcon, View: TodayView },
    collections: {
        label: "Collections",
        icon: itemIcons.collection,
        View: CollectionView,
    },
    notes: { label: "Notes", icon: FileTextIcon, View: NotesView },
    tasks: { label: "Tasks", icon: CircleCheckIcon, View: TasksView },
    bookmarks: { label: "Bookmarks", icon: BookmarkIcon, View: BookmarksView },
    files: { label: "Files", icon: FolderIcon, View: FilesView },
    shared: { label: "Shared", icon: LinkIcon, View: SharedView },
    search: { label: "Search", icon: SearchIcon, View: SearchView },
};

export type AppView = keyof typeof appViews;

export const allViews = Object.keys(appViews) as AppView[];
