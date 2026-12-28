import Link from "next/link";
import { FoundText } from "@/components/found-text";
import { IconBox } from "@/components/icon-box";
import {
    addressOf,
    itemIcons,
    nameOfKind,
    toItemKind,
} from "@/components/item-kinds";
import { toDayInSentence } from "@/lib/day-name";
import type { FoundItem } from "./queries";

type FoundItemRowProps = {
    item: FoundItem;
    /** What the user looks for. The row marks these words. */
    words: string[];
    /** When the results arrived, in milliseconds. */
    now: number;
};

/** The click area is the whole row. */
const rowLink =
    "font-semibold wrap-anywhere outline-none after:absolute after:inset-0 after:rounded-lg focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-ring";

/** One result. It opens the item, and for a bookmark its website. */
export function FoundItemRow({ item, words, now }: FoundItemRowProps) {
    const { id, name, found, url, savedAt } = item;
    const kind = toItemKind(item.kind);

    const title = (
        <span dir="auto" className="line-clamp-2">
            <FoundText text={name ?? `Empty ${kind}`} words={words} />
        </span>
    );

    return (
        <li className="relative -mx-3 flex items-start gap-4 rounded-lg px-3 py-3.5 transition-colors duration-150 not-last:after:absolute not-last:after:inset-x-3 not-last:after:bottom-0 not-last:after:border-b not-last:after:border-border hover:bg-muted/60 motion-reduce:transition-none">
            <IconBox icon={itemIcons[kind]} />

            <div className="min-w-0 flex-1">
                {url ? (
                    <a
                        href={url}
                        target="_blank"
                        // The website does not find out where the user comes from.
                        rel="noreferrer"
                        className={rowLink}
                    >
                        {title}
                        <span className="sr-only">(new tab)</span>
                    </a>
                ) : (
                    <Link href={addressOf(kind, id)} className={rowLink}>
                        {title}
                    </Link>
                )}

                {found && (
                    <p
                        dir="auto"
                        className="mt-0.5 line-clamp-2 wrap-anywhere text-muted-foreground"
                    >
                        <FoundText text={found} words={words} />
                    </p>
                )}

                <p className="mt-0.5 text-sm text-muted-foreground">
                    {nameOfKind(kind)},{" "}
                    <time dateTime={savedAt}>
                        {toDayInSentence(savedAt, now)}
                    </time>
                </p>
            </div>
        </li>
    );
}
