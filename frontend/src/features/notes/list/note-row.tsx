import { GlobeIcon, PinIcon } from "lucide-react";
import { cn } from "cn";
import { FoundText } from "@/components/found-text";
import type { Group } from "@/features/groups/group-kinds";
import { SmallTags } from "@/features/groups/small-tags";
import { PlaceLink } from "../notes-address";
import type { NotePreview } from "../queries";
import { describeNote, toShortMoment } from "./describe-note";

type NoteRowProps = {
    note: NotePreview;
    tags?: Group[];
    /** The words of a search. The row marks them, and shows more of the text. */
    words: string[];
    isOpen: boolean;
    /** When the list arrived, in milliseconds. */
    now: number;
};

/** One note in the list. */
export function NoteRow({ note, tags = [], words, isOpen, now }: NoteRowProps) {
    const { name, text } = describeNote(note);

    return (
        <li>
            <PlaceLink
                place={note.id}
                aria-current={isOpen ? "page" : undefined}
                className="group block rounded-lg px-3 py-2.5 not-aria-current:hover:bg-muted/70 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring aria-current:bg-soft aria-current:text-soft-foreground"
            >
                <span className="flex items-center gap-2">
                    <span
                        dir="auto"
                        className="min-w-0 flex-1 truncate font-semibold"
                    >
                        <FoundText text={name} words={words} />
                    </span>

                    {note.isShared && (
                        <GlobeIcon
                            role="img"
                            aria-label="Shared"
                            className="size-4 shrink-0 text-muted-foreground group-aria-current:text-inherit"
                        />
                    )}

                    {note.pinned && (
                        <PinIcon
                            role="img"
                            aria-label="Pinned"
                            className="size-4 shrink-0 text-muted-foreground group-aria-current:text-inherit"
                        />
                    )}
                </span>

                <span className="mt-0.5 flex gap-2.5 text-sm text-muted-foreground group-aria-current:text-inherit">
                    <time
                        dateTime={note.changedAt}
                        className="shrink-0 tabular-nums"
                    >
                        {toShortMoment(note.changedAt, now)}
                    </time>
                    <span
                        dir="auto"
                        className={cn(
                            "min-w-0",
                            words.length > 0
                                ? "line-clamp-3 wrap-anywhere"
                                : "truncate",
                        )}
                    >
                        <FoundText text={text} words={words} />
                    </span>
                </span>

                <SmallTags tags={tags} />
            </PlaceLink>
        </li>
    );
}
