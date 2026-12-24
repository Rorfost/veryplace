"use client";

import { useEffect, useRef, useState } from "react";
import { cn } from "cn";

/** A sheet of paper that the user can write on. It saves nothing. It only shows how saving feels. */
export function NoteExample() {
    const [isSaving, setIsSaving] = useState(false);
    const timer = useRef<ReturnType<typeof setTimeout>>(undefined);

    useEffect(() => () => clearTimeout(timer.current), []);

    function showSaving() {
        setIsSaving(true);

        clearTimeout(timer.current);
        timer.current = setTimeout(() => setIsSaving(false), 700);
    }

    return (
        <div className="mt-[clamp(1.125rem,2cqw,2rem)] flex min-h-95 flex-1 flex-col rounded-xl bg-card p-[clamp(1.25rem,2.4cqw,2.5rem)] text-[clamp(0.9375rem,1.22cqw,1.25rem)] leading-[1.55] text-card-foreground shadow-overlay lg:min-h-0">
            <div className="mb-[1em] flex justify-between text-[0.82em] text-muted-foreground">
                <span>Trips</span>
                <span className="flex items-center gap-[0.5em]">
                    <span
                        aria-hidden="true"
                        className={cn(
                            "size-[0.55em] rounded-full",
                            isSaving
                                ? "bg-warning motion-safe:animate-breathe"
                                : "bg-success",
                        )}
                    />
                    {isSaving ? "Saving" : "Saved"}
                </span>
            </div>

            <div
                contentEditable
                // React does not change this text again, so the user can.
                suppressContentEditableWarning
                role="textbox"
                aria-multiline="true"
                aria-label="Example note. Try to write in it."
                spellCheck={false}
                onInput={showSaving}
                className="flex-1 cursor-text rounded-sm focus-visible:outline-2 focus-visible:outline-offset-8"
            >
                {exampleNote}
            </div>
        </div>
    );
}

const exampleNote = (
    <>
        <p className="mb-[0.45em] font-display text-[1.85em] leading-[1.12] font-bold tracking-tight">
            Goa trip plan
        </p>
        <p className="mb-[0.8em]">
            Fly on Friday evening and take a taxi to the hotel. Beach first on
            Saturday, then the old town.
        </p>
        <ul className="grid list-[square] gap-[0.35em] pl-[1.3em] marker:text-link">
            <li>Ask Meera about the boat</li>
            <li>Last ferry back is at ten</li>
            <li>Fish place near the bridge</li>
        </ul>
        <p className="mt-[1.35em] mb-[0.3em] text-[1.12em] leading-[1.3] font-semibold">
            Before we leave
        </p>
        <p>
            Water the plants and give Nani the spare key. Print the tickets,
            because the phone will be empty when we need it.
        </p>
    </>
);
