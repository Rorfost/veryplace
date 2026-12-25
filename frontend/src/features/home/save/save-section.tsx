import { Chapter, ChapterHeading } from "../chapter-heading";
import { pageWidth } from "../page-width";
import { SaveExample } from "./save-example";

export function SaveSection() {
    return (
        <Chapter id="save">
            <div className={pageWidth}>
                <SaveExample>
                    <ChapterHeading title="Put it down in seconds">
                        A thought, a due date, a page you want to read, a ticket
                        you will need on Friday. Choose what it is, save it, and
                        it has a place.
                    </ChapterHeading>
                </SaveExample>
            </div>
        </Chapter>
    );
}
