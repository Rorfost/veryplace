import { Chapter, ChapterHeading } from "../chapter-heading";
import { pageWidth } from "../page-width";
import { ShareExample } from "./share-example";

export function ShareSection() {
    return (
        <Chapter id="share">
            <div className={pageWidth}>
                <ChapterHeading title="Share it on your terms">
                    Send a link, a text, a file or a secret. You decide who can
                    open it, how often and until when. Changed your mind? Turn
                    it off.
                </ChapterHeading>

                <ShareExample />
            </div>
        </Chapter>
    );
}
