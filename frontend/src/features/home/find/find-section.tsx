import { ChapterHeading } from "../chapter-heading";
import { SearchExample } from "./search-example";

export function FindSection() {
    return (
        <section
            id="find"
            data-block="cobalt"
            className="mt-[clamp(5.5rem,10cqw,10rem)] scroll-mt-15 pt-[clamp(3.5rem,6.5cqw,6.875rem)] pb-[clamp(4rem,7cqw,7.5rem)] sm:scroll-mt-16.5"
        >
            <ChapterHeading title="Find">
                You remember one word. That is enough. One search looks through
                your notes, tasks, bookmarks, files and links together.
            </ChapterHeading>

            <SearchExample />
        </section>
    );
}
