import { useRef } from "react";
import type { UseInfiniteQueryResult } from "@tanstack/react-query";
import { cn } from "cn";
import { LoadingProblem } from "@/components/loading-problem";
import { Button } from "@/components/ui/button";
import type { ApiError } from "@/lib/api-client";

type ListEndProps = {
    query: Pick<
        UseInfiniteQueryResult<unknown, ApiError>,
        | "error"
        | "fetchNextPage"
        | "hasNextPage"
        | "isFetchingNextPage"
        | "isFetchNextPageError"
    >;
    /** For screen readers, such as "20 links are shown". */
    shown: string;
    /** Such as "We could not load the older links". */
    problem: string;
    /** The text of the button. */
    more?: string;
    className?: string;
    /** The last line. It gets the focus when the button is gone. */
    children: React.ReactNode;
};

/** Below a long list that comes in pages. */
export function ListEnd({
    query,
    shown,
    problem,
    more = "Show older",
    className,
    children,
}: ListEndProps) {
    const lastLine = useRef<HTMLParagraphElement>(null);

    async function showOlder() {
        const { hasNextPage } = await query.fetchNextPage();

        // The button is gone, so the focus needs a new place.
        if (!hasNextPage) {
            lastLine.current?.focus();
        }
    }

    return (
        <div className={cn("flex flex-col items-start gap-5", className)}>
            <p role="status" className="sr-only">
                {shown}
            </p>

            {query.isFetchNextPageError ? (
                <LoadingProblem
                    title={problem}
                    message={query.error?.message ?? ""}
                    loading={query.isFetchingNextPage}
                    onTryAgain={showOlder}
                />
            ) : (
                query.hasNextPage && (
                    <Button
                        variant="outline"
                        loading={query.isFetchingNextPage}
                        onClick={showOlder}
                    >
                        {more}
                    </Button>
                )
            )}

            <p
                ref={lastLine}
                tabIndex={-1}
                className="max-w-prose rounded-sm text-pretty text-muted-foreground outline-offset-4 outline-ring focus-visible:outline-2"
            >
                {children}
            </p>
        </div>
    );
}
