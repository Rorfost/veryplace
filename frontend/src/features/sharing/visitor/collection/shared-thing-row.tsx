import { useId, useState } from "react";
import { cn } from "cn";
import {
    ArrowUpRightIcon,
    ChevronDownIcon,
    CircleCheckIcon,
    DownloadIcon,
} from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { RowLink } from "@/components/row-link";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { LoadingIndicator } from "@/components/ui/spinner";
import { detailsOf } from "@/features/collections/describe-thing";
import type { NoteContent } from "@/features/notes/editor/note-content";
import { SaveButton } from "@/features/saving/save-button";
import type { Work } from "@/features/work/queries";
import { WorkOnThing } from "@/features/work/work-on-thing";
import { NoteReader } from "../note-reader";
import { type SharedThing, useDownload, useSharedNote } from "./queries";

export function nameOfShared({ name, kind, url }: SharedThing) {
    // Its own page asks for the password, so not even the name is here.
    return name ?? (url ? "Protected link" : `Empty ${toItemKind(kind)}`);
}

type SharedThingRowProps = {
    visitKey: string;
    thing: SharedThing;
    canSaveCopy: boolean;
    /** The day where the visitor is. */
    today: string;
    /** Only in a collection with steps. */
    step?: React.ReactNode;
    /** Who does what. Undefined while it loads. */
    work: Work | undefined;
};

/** One thing for a visitor. A note opens right here, and everything else as people know it. */
export function SharedThingRow({
    visitKey,
    thing,
    canSaveCopy,
    today,
    step,
    work,
}: SharedThingRowProps) {
    const { kind, id, url, task } = thing;
    const [isNoteOpen, setIsNoteOpen] = useState(false);
    const noteId = useId();
    const name = nameOfShared(thing);
    const isDone = task?.isDone ?? false;
    const details = task
        ? detailsOf({ ...thing, text: null }, today)
        : detailsOf(thing, today);

    const words = (
        <span
            dir="auto"
            className={cn(
                "line-clamp-3",
                isDone && "text-muted-foreground line-through",
            )}
        >
            {name}
        </span>
    );

    function nameWithAction() {
        if (url) {
            return (
                <RowLink href={url} isWebsite>
                    {words}
                </RowLink>
            );
        }

        if (kind === "NOTE") {
            return (
                <button
                    type="button"
                    aria-expanded={isNoteOpen}
                    aria-controls={isNoteOpen ? noteId : undefined}
                    onClick={() => setIsNoteOpen(!isNoteOpen)}
                    className="block w-full cursor-pointer text-left font-semibold wrap-anywhere outline-none after:absolute after:inset-0 after:rounded-lg focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-ring"
                >
                    {words}
                </button>
            );
        }

        return <p className="font-semibold wrap-anywhere">{words}</p>;
    }

    return (
        <li>
            <div
                className={cn(
                    "relative flex items-start gap-3 rounded-lg px-3 py-3",
                    (url || kind === "NOTE") &&
                        "transition-colors duration-150 hover:bg-muted motion-reduce:transition-none",
                )}
            >
                {step}
                <IconBox
                    icon={itemIcons[toItemKind(kind)]}
                    tone={isDone ? "quiet" : "soft"}
                    className={cn(step && "max-sm:hidden")}
                />

                <div className="min-w-0 flex-1 self-center">
                    {nameWithAction()}

                    {details && !(kind === "NOTE" && isNoteOpen) && (
                        <p
                            dir="auto"
                            className="flex items-center gap-1.5 text-sm text-muted-foreground"
                        >
                            {isDone && (
                                <CircleCheckIcon
                                    aria-hidden="true"
                                    className="size-3.5"
                                />
                            )}
                            <span className="truncate">{details}</span>
                        </p>
                    )}

                    {task && thing.text && (
                        <p
                            dir="auto"
                            className="mt-1 max-w-prose wrap-anywhere whitespace-pre-line"
                        >
                            {thing.text}
                        </p>
                    )}

                    {work && (
                        <WorkOnThing
                            place={{ visitKey }}
                            work={work}
                            placeId={thing.placeId}
                            name={name}
                            today={today}
                        />
                    )}
                </div>

                {/* Something protected has no name here, and no copy. */}
                {canSaveCopy && thing.name && (
                    <SaveButton
                        look="row"
                        source={{ visitKey, inside: { kind, id } }}
                        name={name}
                    />
                )}

                {kind === "FILE" && (
                    <DownloadButton
                        visitKey={visitKey}
                        fileId={id}
                        name={name}
                    />
                )}

                {url && (
                    <ArrowUpRightIcon
                        aria-hidden="true"
                        className="mt-2.5 size-5 shrink-0 text-muted-foreground"
                    />
                )}

                {kind === "NOTE" && (
                    <ChevronDownIcon
                        aria-hidden="true"
                        className={cn(
                            "mt-2.5 size-5 shrink-0 text-muted-foreground transition-transform duration-150 motion-reduce:transition-none",
                            isNoteOpen && "rotate-180",
                        )}
                    />
                )}
            </div>

            {isNoteOpen && (
                <div id={noteId} className="px-3 pt-1 pb-4">
                    <SharedNote visitKey={visitKey} noteId={id} />
                </div>
            )}
        </li>
    );
}

function SharedNote({
    visitKey,
    noteId,
}: {
    visitKey: string;
    noteId: string;
}) {
    const note = useSharedNote(visitKey, noteId);

    if (note.data) {
        // The backend checks each part of the text, so it is always the text of a note.
        const content: NoteContent = note.data.content;

        return (
            <div className="rounded-xl border bg-card p-5 sm:p-7">
                <NoteReader
                    content={content}
                    picturesAddress={note.data.picturesAddress}
                />
            </div>
        );
    }

    return note.error ? (
        <Alert variant="error">{note.error.message}</Alert>
    ) : (
        <LoadingIndicator>Opening the note…</LoadingIndicator>
    );
}

type DownloadButtonProps = { visitKey: string; fileId: string; name: string };

function DownloadButton({ visitKey, fileId, name }: DownloadButtonProps) {
    const download = useDownload(visitKey, fileId);

    return (
        <div className="flex max-w-1/2 shrink-0 flex-col items-end gap-1">
            <Button
                variant="outline"
                size="sm"
                loading={download.isPending}
                aria-label={`Download ${name}`}
                onClick={() => download.mutate()}
            >
                <DownloadIcon aria-hidden="true" />
                Download
            </Button>
            {download.error && (
                <p role="alert" className="text-right text-sm text-destructive">
                    {download.error.message}
                </p>
            )}
        </div>
    );
}
