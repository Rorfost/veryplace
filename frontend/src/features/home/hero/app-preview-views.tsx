import { useState } from "react";
import { cn } from "cn";
import { PlusIcon, SearchIcon } from "lucide-react";
import type { BlockColor } from "@/components/tile";
import { CheckCircle } from "../check-circle";
import { itemIcons, itemNames } from "../item-icon";
import { MarkedText } from "../marked-text";
import {
    bookmarks,
    files,
    findItems,
    notes,
    sharedLinks,
    tasksDueSoon,
    tasksLater,
    tasksToday,
    type SampleItem,
    type SampleTask,
} from "../sample-data";

/* ---- Views ---- */

export function TodayView() {
    return (
        <>
            <ViewTitle>Good morning, Asha</ViewTitle>

            <p className="mb-6 flex items-center gap-3 rounded-[0.55em] border border-input bg-card px-3.5 py-3 text-muted-foreground">
                <PlusIcon aria-hidden="true" className="size-5" />
                Save a note, link, task or file
            </p>

            <div className="grid gap-x-8 gap-y-5 sm:grid-cols-[1.1fr_1fr]">
                <ViewGroup title="Due soon">
                    {tasksDueSoon.map((task) => (
                        <TaskRow key={task.title} task={task} />
                    ))}
                </ViewGroup>

                <ViewGroup title="Shared now">
                    {sharedLinks.slice(0, 3).map((item) => (
                        <ItemRow key={item.title} item={item} />
                    ))}
                </ViewGroup>

                <ViewGroup title="Recent notes" className="hidden sm:block">
                    {["Today", "Yesterday"].map((detail, index) => (
                        <ItemRow
                            key={detail}
                            item={{
                                kind: "note",
                                title: notes[index].title,
                                detail,
                            }}
                        />
                    ))}
                </ViewGroup>

                <ViewGroup title="Bookmarks" className="hidden sm:block">
                    {["Travel", "Food"].map((detail, index) => (
                        <ItemRow
                            key={detail}
                            item={{
                                kind: "bookmark",
                                title: bookmarks[index].title,
                                detail,
                            }}
                        />
                    ))}
                </ViewGroup>
            </div>
        </>
    );
}

export function SearchView() {
    const search = "goa";

    return (
        <>
            <p className="mb-6 flex items-center gap-3 rounded-[0.55em] border border-input bg-card px-3.5 py-3">
                <SearchIcon aria-hidden="true" className="size-5" />
                {search}
            </p>

            {findItems(search).map((item) => (
                <ItemRow
                    key={item.title}
                    item={{ ...item, detail: itemNames[item.kind] }}
                    search={search}
                    isTall
                />
            ))}
        </>
    );
}

export function NotesView() {
    return (
        <div className="sm:-mx-7.5 sm:-my-6.5 sm:grid sm:h-[calc(100%+3.25em)] sm:grid-cols-[15em_minmax(0,1fr)]">
            <div className="hidden border-r px-3 py-5.5 sm:block">
                <ViewTitle className="mb-3 px-2">Notes</ViewTitle>

                {notes.map((note, index) => (
                    <div
                        key={note.title}
                        className={cn(
                            "rounded-[0.45em] px-3 py-2.5",
                            index === 0 && "bg-muted",
                        )}
                    >
                        <p className="truncate font-semibold">{note.title}</p>
                        <p className="truncate text-[0.86em] text-muted-foreground">
                            {note.start}
                        </p>
                    </div>
                ))}
            </div>

            <div className="flex flex-col gap-3 sm:px-8 sm:py-7">
                <ViewTitle className="mb-0">{notes[0].title}</ViewTitle>
                <p>
                    Fly on Friday evening and take a taxi to the hotel. Beach
                    first on Saturday, then the old town.
                </p>
                <p>
                    <strong className="font-semibold">Ask Meera</strong> about
                    the boat to Divar. The last ferry back is at ten.
                </p>

                <p className="mt-2 font-semibold">Dinner</p>
                <p>
                    The fish place near the bridge, or the one with the blue
                    door. Both need a table for four.
                </p>
                <p className="mt-1 text-[0.86em] text-muted-foreground">
                    Saved just now
                </p>
            </div>
        </div>
    );
}

export function TasksView() {
    return (
        <>
            <ViewTitle action="New task">Tasks</ViewTitle>

            <ViewGroup title="Today">
                {tasksToday.map((task) => (
                    <TaskRow key={task.title} task={task} isTall />
                ))}
            </ViewGroup>

            <ViewGroup title="Later" className="mt-6">
                {tasksLater.map((task) => (
                    <TaskRow key={task.title} task={task} isTall />
                ))}
            </ViewGroup>
        </>
    );
}

const siteColors: BlockColor[] = ["sky", "peach", "ink", "coral", "cobalt"];

export function BookmarksView() {
    return (
        <>
            <ViewTitle action="Paste a link">Bookmarks</ViewTitle>

            {bookmarks.map(({ title, site }, index) => (
                <Row key={site} detail={site} isTall>
                    <span
                        aria-hidden="true"
                        data-block={siteColors[index % siteColors.length]}
                        className="grid size-7 shrink-0 place-items-center rounded-[0.3em] font-bold uppercase"
                    >
                        {site.charAt(0)}
                    </span>
                    <span className="truncate">{title}</span>
                </Row>
            ))}
        </>
    );
}

export function FilesView() {
    return (
        <>
            <ViewTitle action="Add a file">Files</ViewTitle>

            {files.map((file) => (
                <ItemRow key={file.title} item={file} isTall />
            ))}
        </>
    );
}

export function SharedView() {
    return (
        <>
            <ViewTitle action="New link">Shared</ViewTitle>

            {sharedLinks.map((link) => (
                <ItemRow key={link.title} item={link} isTall />
            ))}
        </>
    );
}

/* ---- Parts ---- */

function ViewTitle({
    action,
    className,
    children,
}: {
    /** Only a picture of the button that the real view has. */
    action?: string;
    className?: string;
    children: React.ReactNode;
}) {
    return (
        <div
            className={cn(
                "mb-4.5 flex items-center justify-between gap-4",
                className,
            )}
        >
            <p className="font-display text-[1.75em] leading-[1.1] font-bold tracking-tight">
                {children}
            </p>

            {action && (
                <span
                    aria-hidden="true"
                    className="rounded-[0.5em] bg-primary px-3.5 py-2 font-semibold whitespace-nowrap text-primary-foreground"
                >
                    {action}
                </span>
            )}
        </div>
    );
}

function ViewGroup({
    title,
    className,
    children,
}: {
    title: string;
    className?: string;
    children: React.ReactNode;
}) {
    return (
        <div className={className}>
            <p className="mb-2 font-semibold">{title}</p>
            {children}
        </div>
    );
}

type RowProps = {
    detail: string;
    /** For a view that has only one list. */
    isTall?: boolean;
    isUrgent?: boolean;
    children: React.ReactNode;
};

function Row({ detail, isTall, isUrgent, children }: RowProps) {
    return (
        <div
            className={cn(
                "flex items-center gap-3 border-t",
                isTall ? "py-3.5" : "py-2",
            )}
        >
            {children}
            <span
                className={cn(
                    "ml-auto pl-2 text-[0.86em] whitespace-nowrap",
                    isUrgent
                        ? "font-semibold text-error"
                        : "text-muted-foreground",
                )}
            >
                {detail}
            </span>
        </div>
    );
}

function ItemRow({
    item,
    search = "",
    isTall,
}: {
    item: SampleItem;
    search?: string;
    isTall?: boolean;
}) {
    const Icon = itemIcons[item.kind];

    return (
        <Row detail={item.detail} isTall={isTall}>
            <Icon
                aria-hidden="true"
                className="size-5 shrink-0 text-muted-foreground"
            />
            <span className="truncate">
                <MarkedText text={item.title} search={search} />
            </span>
        </Row>
    );
}

function TaskRow({ task, isTall }: { task: SampleTask; isTall?: boolean }) {
    const [isDone, setIsDone] = useState(task.isDone ?? false);

    return (
        <button
            type="button"
            aria-pressed={isDone}
            onClick={() => setIsDone(!isDone)}
            className="block w-full cursor-pointer text-left focus-visible:outline-2"
        >
            <Row detail={task.when} isTall={isTall} isUrgent={task.isUrgent}>
                <CheckCircle
                    isChecked={isDone}
                    className={cn(
                        "size-5",
                        isDone
                            ? "border-primary bg-primary text-primary-foreground"
                            : "border-input",
                    )}
                />
                <span
                    className={cn(
                        "truncate",
                        isDone && "text-muted-foreground line-through",
                    )}
                >
                    {task.title}
                </span>
            </Row>
        </button>
    );
}
