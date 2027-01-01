import { itemIcons } from "@/components/item-kinds";
import { Spinner } from "@/components/ui/spinner";
import type { Group } from "@/features/groups/group-kinds";
import { SmallTags } from "@/features/groups/small-tags";
import { toDayName } from "@/lib/day-name";
import { BookmarkActions } from "./bookmark-actions";
import { describeBookmark } from "./describe-bookmark";
import type { Bookmark } from "./queries";

const CollectionIcon = itemIcons.collection;

type BookmarkRowProps = {
    bookmark: Bookmark;
    /** The collections with this bookmark. */
    collections?: Group[];
    tags?: Group[];
    /** When the list arrived, in milliseconds. */
    now: number;
    onEdit: () => void;
};

/** One bookmark in the list. A click on any place of the row opens the website. */
export function BookmarkRow({
    bookmark,
    collections = [],
    tags = [],
    now,
    onEdit,
}: BookmarkRowProps) {
    const { url, title, description, lookingUp, createdAt } = bookmark;
    const { name, site } = describeBookmark(bookmark);

    return (
        <li className="group relative flex items-start gap-3.5 rounded-lg py-3 pr-1.5 pl-3 transition-colors duration-150 hover:bg-muted/70 motion-reduce:transition-none">
            {/* Not the icon of the website, because loading it would tell others what our users save. */}
            <span
                aria-hidden="true"
                className="grid size-9 shrink-0 place-items-center rounded-lg bg-soft font-display text-base font-bold text-soft-foreground uppercase"
            >
                {[...site][0]}
            </span>

            <div className="min-w-0 flex-1">
                <a
                    href={url}
                    target="_blank"
                    // The website does not find out where the user comes from.
                    rel="noreferrer"
                    className="outline-none after:absolute after:inset-0 after:rounded-lg focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-ring"
                >
                    <span
                        dir="auto"
                        className="line-clamp-2 font-semibold wrap-anywhere"
                    >
                        {name}
                    </span>
                    <span className="sr-only">(new tab)</span>
                </a>

                <p className="mt-0.5 flex flex-wrap items-center gap-x-3 text-sm text-muted-foreground">
                    {title && <span className="min-w-0 truncate">{site}</span>}

                    <time dateTime={createdAt} className="shrink-0">
                        {toDayName(createdAt, now)}
                    </time>

                    {collections.length > 0 && (
                        <span className="flex min-w-0 items-center gap-1">
                            <CollectionIcon
                                aria-hidden="true"
                                className="size-3.5 shrink-0"
                            />
                            <span className="sr-only">Collections:</span>
                            <span dir="auto" className="min-w-0 truncate">
                                {collections.map(({ name }) => name).join(", ")}
                            </span>
                        </span>
                    )}

                    <span role="status">
                        {lookingUp && (
                            <span className="flex items-center gap-1.5">
                                <Spinner className="size-3.5" />
                                Getting the title…
                            </span>
                        )}
                    </span>
                </p>

                {description && (
                    <p
                        dir="auto"
                        className="mt-1 line-clamp-2 text-sm text-pretty wrap-anywhere text-muted-foreground"
                    >
                        {description}
                    </p>
                )}

                <SmallTags tags={tags} />
            </div>

            <div className="relative z-10 -my-0.5 shrink-0">
                <BookmarkActions
                    bookmark={bookmark}
                    name={name}
                    onEdit={onEdit}
                />
            </div>
        </li>
    );
}
