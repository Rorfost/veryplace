import { useState } from "react";
import { cn } from "cn";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { NoteReader } from "@/features/sharing/visitor/note-reader";
import { nameOfMoment } from "@/lib/calendar-day";
import { toLongDate } from "@/lib/long-date";
import { withoutScheme } from "@/lib/short-address";
import { toRows } from "../open-collection/rows";
import type { PlacedThing } from "../queries";
import type { PrintedCollection } from "./print-screen";
import type { PrintedNote } from "./use-printed-notes";

export type PrintedThing = Pick<
    PlacedThing,
    "placeId" | "sectionId" | "kind" | "id" | "name" | "text" | "url" | "task"
>;

type PrintedSheetProps = {
    collection: PrintedCollection;
    owner?: string;
    link?: { url: string; qrCode: string };
    notes: Record<string, PrintedNote | null>;
    ref: React.Ref<HTMLDivElement>;
};

/**
 * What comes out of the printer. Paper is white, so this part is light in the dark theme too.
 * "print.css" hides everything else.
 */
export function PrintedSheet({
    collection,
    owner,
    link,
    notes,
    ref,
}: PrintedSheetProps) {
    const { name, description } = collection;

    return (
        <article
            ref={ref}
            data-paper
            aria-label="Preview"
            className="light rounded-xl border bg-background p-6 text-foreground sm:p-12 print:rounded-none print:border-0 print:p-0"
        >
            <header className="flex items-start justify-between gap-6 border-b-3 border-foreground pb-6">
                <div className="min-w-0">
                    <h2
                        dir="auto"
                        className="font-display text-3xl font-bold tracking-tight wrap-anywhere"
                    >
                        {name}
                    </h2>
                    {description && (
                        <p
                            dir="auto"
                            className="mt-2 text-lg wrap-anywhere whitespace-pre-line"
                        >
                            {description}
                        </p>
                    )}
                    <Origin owner={owner} url={link?.url} />
                </div>

                {link && (
                    // eslint-disable-next-line @next/next/no-img-element -- It is an SVG from our own API.
                    <img
                        src={link.qrCode}
                        alt="QR code that opens this collection"
                        className="size-28 shrink-0 max-sm:size-20"
                    />
                )}
            </header>

            <ol>
                {toRows(collection).map(({ id, section, thing }) =>
                    section ? (
                        <li key={id} className="pt-8 pb-1 break-after-avoid">
                            <h3
                                dir="auto"
                                className="font-display text-2xl font-bold tracking-tight wrap-anywhere"
                            >
                                {section.title}
                            </h3>
                        </li>
                    ) : (
                        thing && (
                            <li
                                key={id}
                                className={cn(
                                    "border-b py-4 last:border-b-0 print:py-2.5",
                                    // A long note may need more than one page.
                                    thing.kind !== "NOTE" &&
                                        "break-inside-avoid",
                                )}
                            >
                                <OneThing
                                    thing={thing}
                                    note={notes[thing.id]}
                                />
                            </li>
                        )
                    ),
                )}
            </ol>
        </article>
    );
}

function Origin({ owner, url }: { owner?: string; url?: string }) {
    const [printedOn] = useState(() => toLongDate(new Date().toISOString()));

    return (
        <p className="mt-3 text-sm wrap-anywhere text-muted-foreground">
            {owner && `Shared by ${owner}. `}
            {`From ${printedOn}. `}
            {url && (
                <>
                    What is new is at{" "}
                    <span className="font-semibold text-foreground">
                        {withoutScheme(url)}
                    </span>
                </>
            )}
        </p>
    );
}

type OneThingProps = { thing: PrintedThing; note?: PrintedNote | null };

function OneThing({ thing, note }: OneThingProps) {
    const { kind, name, text, url, task } = thing;
    const Icon = itemIcons[toItemKind(kind)];
    const title = (
        <p
            dir="auto"
            className={cn(
                "font-semibold wrap-anywhere",
                kind === "NOTE" && "font-display text-xl break-after-avoid",
            )}
        >
            {name ?? (url ? "Protected link" : `Empty ${toItemKind(kind)}`)}
        </p>
    );

    return (
        <div className="flex items-start gap-3">
            {task ? (
                <TaskBox isDone={task.isDone} />
            ) : (
                <Icon
                    aria-hidden="true"
                    className="mt-0.75 size-4.5 shrink-0 text-muted-foreground"
                />
            )}

            <div className="min-w-0 flex-1">
                {title}

                {task?.dueDate && (
                    <p className="text-sm text-muted-foreground">
                        Due:{" "}
                        {nameOfMoment(
                            { date: task.dueDate, time: task.dueTime },
                            // Never "today", because the paper stays for a long time.
                            "",
                        )}
                    </p>
                )}

                {url && (
                    <p className="text-sm wrap-anywhere text-muted-foreground">
                        {url}
                    </p>
                )}

                {note ? (
                    <div className="mt-2 [&_.note-text]:min-h-0 [&_.note-text]:text-base">
                        <NoteReader {...note} />
                    </div>
                ) : (
                    text &&
                    kind !== "BOOKMARK" && (
                        <p
                            dir="auto"
                            className="mt-1 wrap-anywhere whitespace-pre-line"
                        >
                            {text}
                        </p>
                    )
                )}
            </div>
        </div>
    );
}

/** Empty, so people can tick it with a pen. */
const TaskBox = ({ isDone }: { isDone: boolean }) => (
    <svg
        viewBox="0 0 18 18"
        role="img"
        aria-label={isDone ? "Done" : "Not done"}
        fill="none"
        stroke="currentColor"
        strokeWidth={1.5}
        className="mt-0.75 size-4.5 shrink-0"
    >
        <rect x="1" y="1" width="16" height="16" rx="3" />
        {isDone && <path d="m5 9 3 3 5-6" strokeWidth={2} />}
    </svg>
);
