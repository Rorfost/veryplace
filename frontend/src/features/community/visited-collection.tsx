import Link from "next/link";
import { UserTile } from "@/components/user-tile";
import { SaveCount } from "./discover/collection-card";
import { FollowPersonButton } from "./people/follow-person-button";
import { useVisitedCollection } from "./queries";
import { ThankButton } from "./thank-button";

type VisitedCollectionProps = {
    visitKey: string;
    isLoggedIn: boolean;
    /** In place of it for a collection that is not public. */
    children: React.ReactNode;
};

/** On the page of a public collection: who made it, and how many people liked it. */
export function VisitedCollection({
    visitKey,
    isLoggedIn,
    children,
}: VisitedCollectionProps) {
    const visited = useVisitedCollection(visitKey).data;

    if (!visited?.collection) {
        return children;
    }

    const { collection, isAuthorFollowed } = visited;
    const { author, saves, isMine } = collection;

    return (
        <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
            <div className="flex min-w-0 items-center gap-3">
                <UserTile
                    name={author.name}
                    photoUrl={author.photoUrl}
                    className="size-10"
                />
                <div className="min-w-0 leading-snug">
                    <Link
                        href={`/u/${author.username}`}
                        className="rounded-sm font-semibold wrap-anywhere underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                    >
                        {author.name}
                    </Link>
                    <p className="truncate text-muted-foreground">
                        @{author.username}
                    </p>
                </div>
                {!isMine && (
                    <FollowPersonButton
                        size="sm"
                        person={author}
                        isFollowed={isAuthorFollowed}
                        isLoggedIn={isLoggedIn}
                        className="ml-2"
                    />
                )}
            </div>

            <div className="flex items-center gap-5 text-muted-foreground">
                <ThankButton collection={collection} isLoggedIn={isLoggedIn} />
                <SaveCount saves={saves} />
            </div>
        </div>
    );
}
