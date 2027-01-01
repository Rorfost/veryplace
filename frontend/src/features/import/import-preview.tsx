import { useState } from "react";
import { cn } from "cn";
import { ChevronDownIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Progress } from "@/components/ui/progress";
import { countOf } from "@/lib/count-of";
import { withoutScheme } from "@/lib/short-address";
import type { ImportGroup } from "./run-import";
import { type Preview, sizeOf } from "./use-import";

type ImportPreviewProps = {
    preview: Preview;
    isSaving: boolean;
    /** How many things are saved until now. */
    done: number;
    onSave: (groups: ImportGroup[]) => void;
    onStartAgain: () => void;
};

/** What the files have. The user can leave out whole folders. */
export function ImportPreview({
    preview: { groups, known, unknown },
    isSaving,
    done,
    onSave,
    onStartAgain,
}: ImportPreviewProps) {
    const [leftOut, setLeftOut] = useState<Set<ImportGroup>>(new Set());
    const chosen = groups.filter((group) => !leftOut.has(group));
    const total = chosen.reduce((sum, group) => sum + sizeOf(group), 0);

    if (isSaving) {
        return (
            <Progress
                label="Saving your things"
                value={(done / total) * 100}
                detail={`${done} of ${total}. Keep this page open.`}
            />
        );
    }

    if (groups.length === 0) {
        return (
            <div className="flex flex-col items-start gap-5">
                <p className="max-w-prose text-lg text-pretty">
                    We found no bookmarks and no notes in these files. We can
                    read HTML, Markdown and text files.
                </p>
                <Button variant="outline" onClick={onStartAgain}>
                    Choose other files
                </Button>
            </div>
        );
    }

    function toggle(group: ImportGroup, isChosen: boolean) {
        const next = new Set(leftOut);

        if (isChosen) {
            next.delete(group);
        } else {
            next.add(group);
        }

        setLeftOut(next);
    }

    return (
        <div className="flex flex-col gap-6">
            <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                This is in your files. Every folder becomes a collection. Leave
                out what you do not need.
            </p>

            <ul className="flex flex-col divide-y rounded-2xl border bg-card">
                {groups.map((group) => (
                    <GroupRow
                        key={group.name ?? ""}
                        group={group}
                        known={known}
                        isChosen={!leftOut.has(group)}
                        onToggle={(isChosen) => toggle(group, isChosen)}
                    />
                ))}
            </ul>

            {unknown.length > 0 && (
                <p className="text-pretty wrap-anywhere text-muted-foreground">
                    We cannot read {countOf(unknown.length, "file")}:{" "}
                    {unknown.slice(0, 5).join(", ")}
                    {unknown.length > 5 && " and more"}.
                </p>
            )}

            <div className="flex flex-wrap gap-3">
                <Button disabled={total === 0} onClick={() => onSave(chosen)}>
                    Save {countOf(total, "thing")}
                </Button>
                <Button variant="ghost" onClick={onStartAgain}>
                    Choose other files
                </Button>
            </div>
        </div>
    );
}

type GroupRowProps = {
    group: ImportGroup;
    known: Set<string>;
    isChosen: boolean;
    onToggle: (isChosen: boolean) => void;
};

/** Enough to see that it is the right folder. */
const SHOWN_AT_FIRST = 100;

function GroupRow({ group, known, isChosen, onToggle }: GroupRowProps) {
    const [isOpen, setIsOpen] = useState(false);
    const { name, bookmarks, notes } = group;
    const knownHere = bookmarks.filter(({ url }) => known.has(url)).length;
    const entries = [
        ...bookmarks.map(({ url, title }) => ({
            key: url,
            icon: itemIcons.bookmark,
            text: title ?? withoutScheme(url),
            isKnown: known.has(url),
        })),
        ...notes.map(({ id, title }) => ({
            key: id,
            icon: itemIcons.note,
            text: title ?? "Note",
            isKnown: false,
        })),
    ];

    return (
        <li className="p-3 sm:px-5">
            <div className="flex items-center gap-2">
                <label className="flex min-h-control min-w-0 flex-1 cursor-pointer items-center gap-3.5">
                    <Checkbox checked={isChosen} onCheckedChange={onToggle} />
                    <span className="min-w-0">
                        <span dir="auto" className="block truncate font-medium">
                            {name ?? "Without a folder"}
                        </span>
                        <span className="block text-sm text-muted-foreground">
                            {[
                                bookmarks.length > 0 &&
                                    countOf(bookmarks.length, "bookmark"),
                                notes.length > 0 &&
                                    countOf(notes.length, "note"),
                                knownHere > 0 &&
                                    `you already have ${knownHere}`,
                            ]
                                .filter(Boolean)
                                .join(", ")}
                        </span>
                    </span>
                </label>
                <Button
                    variant="ghost"
                    size="icon"
                    aria-expanded={isOpen}
                    aria-label={`Show what is in ${name ?? "the files without a folder"}`}
                    onClick={() => setIsOpen(!isOpen)}
                >
                    <ChevronDownIcon
                        aria-hidden="true"
                        className={cn(
                            "transition-transform duration-150 motion-reduce:transition-none",
                            isOpen && "rotate-180",
                        )}
                    />
                </Button>
            </div>

            {isOpen && (
                <ul className="mt-1 mb-2 flex max-h-80 flex-col gap-1.5 overflow-y-auto pl-8.5">
                    {entries
                        .slice(0, SHOWN_AT_FIRST)
                        .map(({ key, icon: Icon, text, isKnown }) => (
                            <li key={key} className="flex items-center gap-2.5">
                                <Icon
                                    aria-hidden="true"
                                    className="size-4 shrink-0 text-muted-foreground"
                                />
                                <span
                                    dir="auto"
                                    className={cn(
                                        "min-w-0 truncate",
                                        isKnown && "text-muted-foreground",
                                    )}
                                >
                                    {text}
                                </span>
                                {isKnown && (
                                    <span className="shrink-0 text-sm text-muted-foreground">
                                        You have it
                                    </span>
                                )}
                            </li>
                        ))}
                    {entries.length > SHOWN_AT_FIRST && (
                        <li className="text-muted-foreground">
                            and {entries.length - SHOWN_AT_FIRST} more
                        </li>
                    )}
                </ul>
            )}
        </li>
    );
}
