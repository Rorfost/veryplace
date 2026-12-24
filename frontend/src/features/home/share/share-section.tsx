import { ChapterHeading } from "../chapter-heading";
import { ShareExample } from "./share-example";

export function ShareSection() {
    return (
        <section
            id="share"
            className="scroll-mt-15 pt-[clamp(5.5rem,11cqw,10.625rem)] sm:scroll-mt-16.5"
        >
            <ChapterHeading title="Share">
                Send a link, a text, a file or a secret. You decide who can open
                it, how often and until when. Changed your mind? Turn it off.
            </ChapterHeading>

            <ShareExample />
        </section>
    );
}
