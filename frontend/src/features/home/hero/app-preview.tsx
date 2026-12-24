import { cn } from "cn";
import {
    BookmarkIcon,
    CircleCheckIcon,
    FileTextIcon,
    FolderIcon,
    HouseIcon,
    LinkIcon,
    SearchIcon,
} from "lucide-react";
import { Logo } from "@/components/logo";
import {
    BookmarksView,
    FilesView,
    NotesView,
    SearchView,
    SharedView,
    TasksView,
    TodayView,
} from "./app-preview-views";

const views = {
    today: { label: "Today", Icon: HouseIcon, View: TodayView },
    search: { label: "Search", Icon: SearchIcon, View: SearchView },
    notes: { label: "Notes", Icon: FileTextIcon, View: NotesView },
    tasks: { label: "Tasks", Icon: CircleCheckIcon, View: TasksView },
    bookmarks: {
        label: "Bookmarks",
        Icon: BookmarkIcon,
        View: BookmarksView,
    },
    files: { label: "Files", Icon: FolderIcon, View: FilesView },
    shared: { label: "Shared", Icon: LinkIcon, View: SharedView },
};

export type AppView = keyof typeof views;

const allViews = Object.keys(views) as AppView[];

/** A phone has space for five. */
const phoneViews: AppView[] = [
    "today",
    "notes",
    "tasks",
    "bookmarks",
    "shared",
];

type AppPreviewProps = {
    view: AppView;
    onViewChange: (view: AppView) => void;
};

/**
 * A small working picture of the app, with example data. On large screens it grows and shrinks with
 * the page like an image: every size inside depends on its text size, also the spacing of Tailwind.
 */
export function AppPreview({ view, onViewChange }: AppPreviewProps) {
    const { View } = views[view];

    return (
        <div
            role="group"
            aria-label="A preview of VeryPlace. Choose a part to look around."
            className="grid min-h-0 min-w-0 grid-rows-[minmax(0,1fr)_auto] overflow-hidden rounded-xl bg-background text-[0.875rem] leading-[1.45] text-foreground shadow-overlay [--spacing:0.25em] sm:grid-cols-[12.6em_minmax(0,1fr)] sm:grid-rows-1 sm:text-[1.6cqw] lg:text-[1.25cqw] xl:text-[0.965cqw]"
        >
            <div className="hidden flex-col gap-0.5 bg-muted px-3 py-4 sm:flex">
                <Logo className="mx-2 mt-1 mb-4 h-[1.45em] w-auto self-start" />

                {allViews.map((name) => {
                    const { label, Icon } = views[name];

                    return (
                        <button
                            key={name}
                            type="button"
                            aria-pressed={name === view}
                            onClick={() => onViewChange(name)}
                            className="flex cursor-pointer items-center gap-3 rounded-[0.45em] px-2.5 py-2 text-left font-medium text-muted-foreground transition-colors hover:text-foreground focus-visible:outline-2 aria-pressed:bg-card aria-pressed:text-foreground motion-reduce:transition-none"
                        >
                            <Icon aria-hidden="true" className="size-5" />
                            {label}
                        </button>
                    );
                })}

                <p className="mt-auto flex items-center gap-2.5 px-2 py-1.5 font-medium">
                    <span
                        aria-hidden="true"
                        className="grid size-7.5 place-items-center rounded-full bg-highlight font-bold text-highlight-foreground"
                    >
                        A
                    </span>
                    Asha Rao
                </p>
            </div>

            {/* The key starts the animation again for each view. */}
            <div
                key={view}
                className="min-h-0 min-w-0 overflow-hidden px-4.5 py-5 motion-safe:animate-appear sm:px-7.5 sm:py-6.5"
            >
                <View />
            </div>

            <div className="flex justify-around border-t bg-card p-1 sm:hidden">
                {phoneViews.map((name) => {
                    const { label, Icon } = views[name];

                    return (
                        <button
                            key={name}
                            type="button"
                            aria-label={label}
                            aria-pressed={name === view}
                            onClick={() => onViewChange(name)}
                            className={cn(
                                "grid size-[2.75rem] cursor-pointer place-items-center text-muted-foreground focus-visible:outline-2",
                                name === view && "text-link",
                            )}
                        >
                            <Icon
                                aria-hidden="true"
                                className="size-[1.375rem]"
                            />
                        </button>
                    );
                })}
            </div>
        </div>
    );
}
