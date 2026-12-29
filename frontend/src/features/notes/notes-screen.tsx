"use client";

import { useRef, useState } from "react";
import dynamic from "next/dynamic";
import { cn } from "cn";
import { PlusIcon } from "lucide-react";
import { FreshVisit } from "@/components/fresh-visit";
import { buttonVariants } from "@/components/ui/button-variants";
import { SearchInput } from "@/components/ui/search-input";
import { BackLink } from "@/components/back-link";
import { useCollectionInAddress } from "@/features/collections/back-to-collection";
import { useGroupFilter } from "@/features/groups/group-filter";
import { GroupFilters } from "@/features/groups/group-filters";
import { useScrollPlace } from "@/lib/use-scroll-place";
import { useSettled } from "@/lib/use-settled";
import { NoteList } from "./list/note-list";
import { UnsentNotes } from "./list/unsent-notes";
import { openPlace, PlaceLink } from "./notes-address";
import { useUnsentNotes } from "./saving/use-unsent-notes";
import { useOpenNote } from "./use-open-note";

/** Only in the browser, because the editor and the drafts are not on the server. */
const NotePane = dynamic(
    () => import("./open-note/note-pane").then(({ NotePane }) => NotePane),
    { ssr: false },
);

const WAIT_AFTER_LAST_LETTER = 250;

/**
 * The list and the open note. On a large screen they are next to each other, and an empty note waits
 * for the first letter. On a phone, the note takes the place of the list.
 */
export function NotesScreen() {
    const filter = useGroupFilter("noteFolder");
    const collection = useCollectionInAddress();
    const { place, noteId, isNew, groups } = useOpenNote(
        filter,
        collection?.id,
    );
    const isListOpen = place === undefined;
    const unsentNotes = useUnsentNotes(noteId);

    // It is not in the address, because words from private notes should not be in the history of the browser.
    const [typed, setTyped] = useState("");
    const search = useSettled(typed.trim(), WAIT_AFTER_LAST_LETTER);
    const searchInput = useRef<HTMLInputElement>(null);

    useScrollPlace(isListOpen, noteId);

    return (
        <div className="-mx-(--page-x) -mt-6 -mb-(--page-bottom) flex flex-1 flex-col md:-mt-10 lg:grid lg:grid-cols-[18rem_minmax(0,1fr)] xl:grid-cols-[21rem_minmax(0,1fr)]">
            <section
                aria-label="Your notes"
                className={cn(
                    "px-(--page-x) pt-6 pb-(--page-bottom) md:pt-10 lg:sticky lg:top-0 lg:h-dvh lg:overflow-y-auto lg:overscroll-contain lg:px-3 lg:pt-5",
                    !isListOpen && "max-lg:hidden",
                )}
            >
                {collection && (
                    <div className="lg:pl-3">
                        <BackLink href={collection.href}>
                            {collection.name}
                        </BackLink>
                    </div>
                )}

                <div className="mb-5 flex items-center justify-between gap-4 lg:pl-3">
                    <h1 className="font-display text-3xl font-bold tracking-tight md:max-lg:text-4xl">
                        Notes
                    </h1>

                    <PlaceLink
                        place="new"
                        className={cn(buttonVariants(), "pr-4.5 pl-3.5")}
                    >
                        <PlusIcon aria-hidden="true" />
                        New note
                    </PlaceLink>
                </div>

                <UnsentNotes notes={unsentNotes} />

                <div className="mb-4 flex flex-col gap-2 lg:pl-3">
                    <SearchInput
                        ref={searchInput}
                        label="Search your notes"
                        placeholder="Search"
                        maxLength={100}
                        value={typed}
                        onChange={({ target }) => setTyped(target.value)}
                    />
                    <GroupFilters folders="noteFolder" filter={filter} />
                </div>

                <div className="max-lg:-mx-3">
                    <NoteList
                        place={place}
                        filter={filter}
                        search={search}
                        onClearSearch={() => {
                            setTyped("");
                            searchInput.current?.focus();
                        }}
                    />
                </div>
            </section>

            <section
                aria-label="Note"
                className={cn(
                    "flex min-w-0 flex-1 flex-col bg-card lg:border-l",
                    isListOpen && "max-lg:hidden",
                )}
            >
                {/* On a phone, the list with the heading of the page is not there. */}
                <h1 className="sr-only lg:hidden">Note</h1>

                <FreshVisit>
                    <NotePane
                        key={noteId}
                        noteId={noteId}
                        isNew={isNew}
                        groups={groups}
                        autoFocus={place === "new"}
                        onWrite={() => {
                            if (place !== noteId) {
                                openPlace(noteId, { replace: true });
                            }
                        }}
                    />
                </FreshVisit>
            </section>
        </div>
    );
}
