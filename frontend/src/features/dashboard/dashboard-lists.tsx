import { CopyButton } from "@/components/ui/copy-button";
import { Spinner } from "@/components/ui/spinner";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { describeBookmark } from "@/features/bookmarks/describe-bookmark";
import { describeContent } from "@/features/collections/describe-thing";
import { useCollections } from "@/features/collections/queries";
import {
    describeNote,
    toShortMoment,
} from "@/features/notes/list/describe-note";
import { describeOpens } from "@/features/sharing/owner/item-state";
import { momentIn } from "@/lib/calendar-day";
import { toDayName } from "@/lib/day-name";
import { withoutScheme } from "@/lib/short-address";
import { DashboardPart } from "./dashboard-part";
import { DashboardRow } from "./dashboard-row";
import { DueTaskRow } from "./due-task-row";
import type { Dashboard } from "./queries";

type DashboardListsProps = {
    dashboard: Dashboard;
    /** When it arrived, in milliseconds. */
    now: number;
};

/** What to do next, and the newest things of the user. */
export function DashboardLists({ dashboard, now }: DashboardListsProps) {
    const today = momentIn(useTimeZone(), now).date;

    return (
        <div className="grid max-w-5xl gap-x-14 gap-y-10 motion-safe:animate-appear @3xl:grid-cols-2">
            <DashboardPart
                kind="task"
                title="Due soon"
                emptyText="Nothing is due in the next 7 days."
            >
                {dashboard.tasks.map((task) => (
                    <DueTaskRow
                        key={task.id}
                        task={task}
                        today={today}
                        now={now}
                    />
                ))}
            </DashboardPart>

            <RecentCollections now={now} />

            <DashboardPart
                kind="note"
                title="Recent notes"
                emptyText="The notes that you wrote last will stand here."
            >
                {dashboard.notes.map((note) => {
                    const { name, text } = describeNote(note);

                    return (
                        <DashboardRow
                            key={note.id}
                            href={`/notes/${note.id}`}
                            title={name}
                            details={text}
                            side={toShortMoment(note.changedAt, now)}
                        />
                    );
                })}
            </DashboardPart>

            <DashboardPart
                kind="bookmark"
                title="Recent bookmarks"
                emptyText="The websites that you save will stand here."
            >
                {dashboard.bookmarks.map((bookmark) => {
                    const { name, site } = describeBookmark(bookmark);

                    return (
                        <DashboardRow
                            key={bookmark.id}
                            href={bookmark.url}
                            isWebsite
                            title={name}
                            details={
                                bookmark.lookingUp ? <GettingTheTitle /> : site
                            }
                            side={toDayName(bookmark.createdAt, now)}
                        />
                    );
                })}
            </DashboardPart>

            <DashboardPart
                kind="link"
                title="Recent links"
                emptyText="Your short links will stand here, and you will see how often people open them."
            >
                {dashboard.links.map((link) => {
                    // Its end is the important part, and a phone would cut it off.
                    const title = new URL(link.shortUrl).pathname;

                    return (
                        <DashboardRow
                            key={link.id}
                            href={`/links/${link.id}`}
                            title={title}
                            details={withoutScheme(link.targetUrl)}
                            side={describeOpens(link)}
                            action={
                                <CopyButton
                                    text={link.shortUrl}
                                    label={`Copy link ${title}`}
                                    hasOnlyIcon
                                    variant="ghost"
                                />
                            }
                        />
                    );
                })}
            </DashboardPart>
        </div>
    );
}

const MAX_COLLECTIONS = 5;

function RecentCollections({ now }: Pick<DashboardListsProps, "now">) {
    const collections = useCollections().data ?? [];

    return (
        <DashboardPart
            kind="collection"
            title="Recent collections"
            emptyText="Everything about one topic can stand together here."
        >
            {collections
                .slice(0, MAX_COLLECTIONS)
                .map(({ id, name, things, changedAt }) => (
                    <DashboardRow
                        key={id}
                        href={`/collections/${id}`}
                        title={name}
                        details={describeContent(things)}
                        side={toShortMoment(changedAt, now)}
                    />
                ))}
        </DashboardPart>
    );
}

function GettingTheTitle() {
    return (
        <span className="flex items-center gap-1.5">
            <Spinner className="size-3.5" />
            Getting the title…
        </span>
    );
}
