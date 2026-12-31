import { CopyButton } from "@/components/ui/copy-button";
import { SharedBy } from "@/features/access/shared-by";
import { BackInToolbar } from "@/features/collections/back-to-collection";
import { NoteReader } from "@/features/sharing/visitor/note-reader";
import { plainTextOf } from "../editor/note-content";
import { picturesAddressOf } from "../editor/pictures/note-picture";
import { PlaceLink } from "../notes-address";
import type { Note } from "../queries";

/** A note of somebody else, for a person who can only view it. */
export function NoteToRead({ note }: { note: Note }) {
    const { title, content, access } = note;
    const text = plainTextOf(content);

    return (
        <div className="@container flex flex-1 flex-col">
            <div className="sticky top-0 z-20 flex min-h-13 items-center border-b bg-card px-2 @min-[50rem]:px-3">
                <BackInToolbar PlaceLink={PlaceLink} isFromOthers>
                    Notes
                </BackInToolbar>

                <div className="ml-auto">
                    <CopyButton
                        text={text}
                        label="Copy text"
                        size="sm"
                        variant="ghost"
                    />
                </div>
            </div>

            <article className="mx-auto flex w-full max-w-184 flex-1 flex-col px-5 pt-6 pb-24 md:px-8 md:pt-8">
                {title && (
                    <h2
                        dir="auto"
                        className="mb-4 font-display text-2xl font-bold tracking-tight wrap-anywhere md:text-3xl"
                    >
                        {title}
                    </h2>
                )}

                <div className="mb-6 text-sm">
                    <SharedBy
                        access={access}
                        thing={{
                            kind: "NOTE",
                            itemId: note.id,
                            name: note.title || "Note",
                        }}
                    />
                </div>

                {text === "" ? (
                    <p className="text-muted-foreground">This note is empty.</p>
                ) : (
                    <NoteReader
                        content={content}
                        picturesAddress={picturesAddressOf(note.id)}
                    />
                )}
            </article>
        </div>
    );
}
