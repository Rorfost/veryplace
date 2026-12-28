import { useEffect, useRef, useState } from "react";
import { cn } from "cn";
import { notes } from "../sample-data";

/** A list of notes, and the first one open. The user can write in it, but nothing is saved. */
export function NotesView() {
    const [isSaving, setIsSaving] = useState(false);
    const timer = useRef<ReturnType<typeof setTimeout>>(undefined);

    useEffect(() => () => clearTimeout(timer.current), []);

    function showSaving() {
        setIsSaving(true);

        clearTimeout(timer.current);
        timer.current = setTimeout(() => setIsSaving(false), 700);
    }

    return (
        <div className="flex min-h-full md:-ml-4">
            <ul className="hidden w-64 shrink-0 border-r py-5 pr-3 pl-7 lg:block">
                {notes.map(({ title, start }, index) => (
                    <li
                        key={title}
                        className={cn(
                            "rounded-lg px-3 py-2.5",
                            index === 0 && "bg-soft text-soft-foreground",
                        )}
                    >
                        <p className="truncate font-semibold">{title}</p>
                        <p
                            className={cn(
                                "truncate text-sm",
                                index > 0 && "text-muted-foreground",
                            )}
                        >
                            {start}
                        </p>
                    </li>
                ))}
            </ul>

            <div className="flex min-w-0 flex-1 flex-col px-5 py-6 sm:px-9 sm:py-7">
                <p className="mb-5 flex items-center justify-between text-sm text-muted-foreground">
                    Trips
                    <span className="flex items-center gap-2">
                        <span
                            aria-hidden="true"
                            className={cn(
                                "size-2 rounded-full",
                                isSaving
                                    ? "bg-warning motion-safe:animate-breathe"
                                    : "bg-success",
                            )}
                        />
                        {isSaving ? "Saving" : "Saved"}
                    </span>
                </p>

                <div
                    contentEditable
                    // React does not change this text again, so the user can.
                    suppressContentEditableWarning
                    role="textbox"
                    aria-multiline="true"
                    aria-label="Example note. Try to write in it."
                    spellCheck={false}
                    onInput={showSaving}
                    className="max-w-[36em] flex-1 cursor-text rounded-sm outline-offset-8 outline-ring focus-visible:outline-2"
                >
                    {exampleNote}
                </div>
            </div>
        </div>
    );
}

const exampleNote = (
    <>
        <p className="mb-3 font-display text-2xl font-bold tracking-tight">
            Goa trip plan
        </p>
        <p className="mb-4">
            Fly on Friday evening and take a taxi to the hotel. Beach first on
            Saturday, then the old town.
        </p>
        <ul className="grid list-disc gap-1 pl-5 marker:text-link">
            <li>Ask Meera about the boat</li>
            <li>Last ferry back is at ten</li>
            <li>Fish place near the bridge</li>
        </ul>
        <p className="mt-6 mb-1 text-lg font-semibold">Before we leave</p>
        <p>
            Water the plants and give Nani the spare key. Print the tickets,
            because the phone will be empty when we need it.
        </p>
    </>
);
