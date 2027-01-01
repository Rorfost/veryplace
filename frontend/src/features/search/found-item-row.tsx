import { FoundText } from "@/components/found-text";
import { IconBox } from "@/components/icon-box";
import {
    addressOf,
    itemIcons,
    nameOfKind,
    toItemKind,
} from "@/components/item-kinds";
import { AddToCollectionButton } from "@/features/collections/add-to-collection-button";
import { RowLink } from "@/components/row-link";
import { toDayInSentence } from "@/lib/day-name";
import { canBeInCollection, type FoundItem } from "./queries";

type FoundItemRowProps = {
    item: FoundItem;
    /** What the user looks for. The row marks these words. */
    words: string[];
    /** When the results arrived, in milliseconds. */
    now: number;
};

/** One result. It opens the item, and for a bookmark its website. */
export function FoundItemRow({ item, words, now }: FoundItemRowProps) {
    const { id, name, found, url, owner, savedAt } = item;
    const kind = toItemKind(item.kind);

    return (
        <li className="relative -mx-3 flex items-start gap-3.5 rounded-lg px-3 py-3 transition-colors duration-150 not-last:after:absolute not-last:after:inset-x-3 not-last:after:bottom-0 not-last:after:border-b not-last:after:border-border hover:bg-muted/60 motion-reduce:transition-none">
            <IconBox icon={itemIcons[kind]} />

            <div className="min-w-0 flex-1">
                <RowLink
                    href={url ?? addressOf(kind, id)}
                    isWebsite={url !== null}
                >
                    <span dir="auto" className="line-clamp-2">
                        <FoundText
                            text={name ?? `Empty ${kind}`}
                            words={words}
                        />
                    </span>
                </RowLink>

                {found && (
                    <p
                        dir="auto"
                        className="mt-0.5 line-clamp-2 wrap-anywhere text-muted-foreground"
                    >
                        <FoundText text={found} words={words} />
                    </p>
                )}

                <p className="mt-0.5 text-sm text-muted-foreground">
                    {nameOfKind(kind)}
                    {owner && ` from ${owner}`},{" "}
                    <time dateTime={savedAt}>
                        {toDayInSentence(savedAt, now)}
                    </time>
                </p>
            </div>

            {/* A thing of somebody else has an owner here, and only the owner decides where it is. */}
            {!owner && canBeInCollection(item) && (
                <div className="relative z-10 -my-0.5 -mr-2">
                    <AddToCollectionButton
                        thing={{ kind: item.kind, id }}
                        name={name ?? `empty ${kind}`}
                    />
                </div>
            )}
        </li>
    );
}
