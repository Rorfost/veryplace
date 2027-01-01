import Link from "next/link";
import { BookmarkIcon } from "lucide-react";
import { UserTile } from "@/components/user-tile";
import { CollectionCover } from "@/features/collections/look/collection-cover";
import { countOf } from "@/lib/count-of";
import type { PublicCollection } from "../queries";
import { ThankButton } from "../thank-button";

/** As many cards next to each other as there is space for. */
export const CARD_GRID =
    "grid gap-x-5 gap-y-8 @md:grid-cols-2 @4xl:grid-cols-3 @4xl:gap-x-6";

/** The link of a card covers all of it. Everything else that somebody can tap is above this link. */
export const cardLink =
    "font-semibold outline-none after:absolute after:inset-0 after:rounded-xl focus-visible:after:outline-2 focus-visible:after:outline-offset-4 focus-visible:after:outline-ring";

export const cardCover =
    "aspect-[16/9] overflow-hidden rounded-xl bg-muted transition-opacity duration-150 group-hover:opacity-90 motion-reduce:transition-none";

type CollectionCardProps = {
    collection: PublicCollection;
    isLoggedIn: boolean;
    /** On the page of the author, where everybody knows who it is. */
    hidesAuthor?: boolean;
};

/** A public collection: its cover, its name, who made it, and how many people liked it. */
export function CollectionCard({
    collection,
    isLoggedIn,
    hidesAuthor = false,
}: CollectionCardProps) {
    const { name, path, author, things, saves } = collection;

    return (
        <li className="group relative flex min-w-0 flex-col">
            <div className={cardCover}>
                <CollectionCover
                    pattern={collection.coverPattern}
                    pictureUrl={collection.coverUrl}
                    seed={path}
                />
            </div>

            <h3 className="mt-3 leading-snug">
                {/* Not a Link, because Next.js would open the collection before the click. */}
                <a href={path} className={cardLink}>
                    <span dir="auto" className="line-clamp-2 wrap-anywhere">
                        {name}
                    </span>
                </a>
            </h3>

            {!hidesAuthor && (
                <Link
                    href={`/u/${author.username}`}
                    className="relative z-10 mt-2 flex max-w-full items-center gap-2 self-start rounded-sm text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    <UserTile
                        name={author.name}
                        photoUrl={author.photoUrl}
                        className="size-6 text-xs"
                    />
                    <span dir="auto" className="truncate">
                        {author.name}
                    </span>
                </Link>
            )}

            <div className="mt-2 flex items-center gap-4 text-muted-foreground">
                <ThankButton
                    collection={collection}
                    isLoggedIn={isLoggedIn}
                    className="z-10"
                />
                <SaveCount saves={saves} />
                <span className="tabular-nums">{countOf(things, "thing")}</span>
            </div>
        </li>
    );
}

/** How many people saved their own copy. */
export function SaveCount({ saves }: { saves: number }) {
    return (
        <span
            title="Saved copies"
            className="flex items-center gap-1.5 tabular-nums"
        >
            <BookmarkIcon aria-hidden="true" className="size-4.5" />
            <span className="sr-only">Saved copies:</span>
            {saves.toLocaleString("en")}
        </span>
    );
}
