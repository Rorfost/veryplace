import { Chapter, ChapterHeading } from "../chapter-heading";
import { pageWidth } from "../page-width";
import { TogetherExample } from "./together-example";

export function TogetherSection() {
    return (
        <Chapter id="together" className="bg-muted">
            <div className={pageWidth}>
                <ChapterHeading title="One topic, one collection, one link">
                    Everything about it has one place, and stays in your order.
                    Share it, and your friends see all of it, also what you add
                    tomorrow. What is only for you stays hidden. Try it.
                </ChapterHeading>

                <TogetherExample />
            </div>
        </Chapter>
    );
}
