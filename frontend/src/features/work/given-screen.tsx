import { LoadingProblem } from "@/components/loading-problem";
import { MoreDetails } from "@/components/more-details";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { momentIn } from "@/lib/calendar-day";
import { countOf } from "@/lib/count-of";
import { GivenRow } from "./given-row";
import { type MyWork, useMyWork } from "./queries";

/** What comes first has the nearest day. Without a day, it is at the end. */
export const byDay = (
    a: Pick<MyWork, "untilDay">,
    b: Pick<MyWork, "untilDay">,
) => (a.untilDay ?? "9999").localeCompare(b.untilDay ?? "9999");

/** Everything that this person took or got in a collection. */
export function GivenList() {
    const mine = useMyWork();
    const today = momentIn(useTimeZone(), mine.dataUpdatedAt).date;

    if (mine.isPending) {
        return <LoadingIndicator>Loading your part…</LoadingIndicator>;
    }

    if (mine.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load your part"
                message={mine.error.message}
                loading={mine.isFetching}
                onTryAgain={() => mine.refetch()}
            />
        );
    }

    const work = mine.data?.work ?? [];
    const open = work.filter(({ isDone }) => !isDone).toSorted(byDay);
    const done = work.filter(({ isDone }) => isDone);

    if (work.length === 0) {
        return (
            <NoItemsYet text="Nothing yet. When you take something in a collection, or somebody gives you something, it stands here." />
        );
    }

    return (
        <>
            {open.length === 0 && (
                <p className="py-4 text-muted-foreground">
                    You finished everything.
                </p>
            )}
            <ul className="-mx-3">
                {open.map((item) => (
                    <GivenRow key={item.id} item={item} today={today} />
                ))}
            </ul>

            {done.length > 0 && (
                <div className="mt-4">
                    <MoreDetails
                        title={countOf(
                            done.length,
                            "thing done",
                            "things done",
                        )}
                    >
                        <ul className="-mx-3">
                            {done.map((item) => (
                                <GivenRow
                                    key={item.id}
                                    item={item}
                                    today={today}
                                />
                            ))}
                        </ul>
                    </MoreDetails>
                </div>
            )}
        </>
    );
}
