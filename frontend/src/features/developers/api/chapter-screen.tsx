import { BackLink } from "@/components/back-link";
import { JumpLink } from "@/components/jump-link";
import { PageHeading } from "@/components/page-heading";
import { type Chapter, operationsOf } from "./contract";
import { MethodMark } from "./method-mark";
import { OperationSection } from "./operation-section";

/** One chapter of the API, with a list of its addresses at the top. */
export function ChapterScreen({ chapter }: { chapter: Chapter }) {
    const operations = operationsOf(chapter.slug);

    return (
        <>
            <BackLink href="/developers/api">All chapters</BackLink>
            <PageHeading>{chapter.name}</PageHeading>
            <p className="mt-3 max-w-prose text-lg text-pretty text-muted-foreground">
                {chapter.description}
            </p>

            {/* With only one, the list would say the same as the part below it. */}
            {operations.length > 1 && (
                <nav aria-label="In this chapter" className="mt-6 mb-8">
                    <ul className="grid gap-x-10 @3xl:grid-cols-2">
                        {operations.map(({ id, method, summary }) => (
                            <li key={id}>
                                <JumpLink
                                    to={id}
                                    className="flex min-h-10 items-center gap-3 rounded-sm py-1.5 hover:underline focus-visible:outline-2 focus-visible:outline-ring"
                                >
                                    <MethodMark method={method} />
                                    <span className="min-w-0 text-pretty">
                                        {summary}
                                    </span>
                                </JumpLink>
                            </li>
                        ))}
                    </ul>
                </nav>
            )}

            {operations.map((operation) => (
                <OperationSection key={operation.id} operation={operation} />
            ))}
        </>
    );
}
