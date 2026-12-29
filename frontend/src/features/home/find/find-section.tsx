import { cn } from "cn";
import { Chapter, ChapterHeading } from "../chapter-heading";
import { pageWidth } from "../page-width";
import { SearchExample } from "./search-example";

/** On navy, so the marked words are the brightest thing on the screen. */
export function FindSection() {
    return (
        <Chapter id="find" data-field="brand">
            <div
                className={cn(
                    pageWidth,
                    "grid grid-cols-1 gap-x-16 gap-y-10 lg:grid-cols-[5fr_7fr]",
                )}
            >
                <ChapterHeading title="One word is enough">
                    You remember a part of it. One search looks through your
                    collections, notes, tasks, bookmarks, files and links
                    together.
                </ChapterHeading>

                <SearchExample />
            </div>
        </Chapter>
    );
}
