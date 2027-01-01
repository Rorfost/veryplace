"use client";

import { cn } from "cn";
import {
    BellIcon,
    GlobeIcon,
    type LucideIcon,
    PrinterIcon,
    UsersIcon,
} from "lucide-react";
import { BackLink } from "@/components/back-link";
import { canEdit, canOnlyAdd, isMine } from "@/features/access/own-thing";
import { OthersButton } from "@/features/access/people/others-button";
import { isOpenForPeople, useThingAccess } from "@/features/access/queries";
import { SharedBy } from "@/features/access/shared-by";
import { MainHeading } from "@/components/main-heading";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { OneBox } from "@/features/one-box/one-box";
import { Comments } from "@/features/comments/comments";
import { VoteList } from "@/features/votes/vote-list";
import { countOf } from "@/lib/count-of";
import { WaitingNotice } from "../collecting/waiting-notice";
import { FollowButton } from "../follow/follow-button";
import { Cover } from "../look/cover";
import { NewsLine } from "../news/news-mark";
import { useNews } from "../news/use-news";
import { type Collection, useCollection } from "../queries";
import {
    ShareCollection,
    toAccessThing,
    useIsOpenForOthers,
} from "../share/share-collection";
import { StepProgress } from "../steps/step-progress";
import { AddMenu } from "./add-menu";
import { CollectionActions } from "./collection-actions";
import { ThingList } from "./thing-list";

/** One collection, with everything in it. */
export function CollectionScreen({ collectionId }: { collectionId: string }) {
    const collection = useCollection(collectionId);

    return (
        <div
            className={cn(
                "@container",
                // Pictures need more space than lines of text.
                collection.data?.look === "GALLERY" ? "max-w-5xl" : "max-w-4xl",
            )}
        >
            {collection.data && !isMine(collection.data.access) ? (
                <BackLink href="/shared">Shared</BackLink>
            ) : (
                <BackLink href="/collections">Collections</BackLink>
            )}

            {collection.isPending && (
                <LoadingIndicator>Loading your collection…</LoadingIndicator>
            )}

            {collection.isLoadingError && (
                <ItemProblem
                    kind="collection"
                    error={collection.error}
                    loading={collection.isFetching}
                    onTryAgain={() => collection.refetch()}
                    listHref="/collections"
                />
            )}

            {collection.data && <OpenCollection collection={collection.data} />}
        </div>
    );
}

function OpenCollection({ collection }: { collection: Collection }) {
    const { access, name, description, things, hasSteps, tickedPlaceIds } =
        collection;
    const isOwner = isMine(access);
    const news = useNews(collection.id, collection);

    return (
        <>
            {collection.cover && (
                <div className="mb-6">
                    <Cover cover={collection.cover} />
                </div>
            )}

            <div className="flex items-start justify-between gap-3">
                <MainHeading className="min-w-0 text-3xl wrap-anywhere md:text-4xl">
                    {name}
                </MainHeading>
                {isOwner && (
                    <div className="flex shrink-0 items-center gap-1">
                        <ShareCollection collection={collection} />
                        <CollectionActions collection={collection} />
                    </div>
                )}
            </div>

            {description && (
                <p
                    dir="auto"
                    className="mt-3 max-w-prose text-lg text-pretty wrap-anywhere whitespace-pre-line text-muted-foreground"
                >
                    {description}
                </p>
            )}

            {!isOwner && (
                <div className="mt-6 flex flex-wrap items-center gap-3">
                    <SharedBy
                        access={access}
                        thing={{
                            kind: "COLLECTION",
                            itemId: collection.id,
                            name,
                        }}
                    />
                    {canEdit(access) && (
                        <OthersButton
                            thing={{
                                kind: "COLLECTION",
                                itemId: collection.id,
                            }}
                        />
                    )}
                    <FollowButton
                        place={{ collectionId: collection.id }}
                        isFollowing={collection.isFollowing}
                    />
                    <ButtonLink
                        href={`/collections/${collection.id}/print`}
                        variant="ghost"
                    >
                        <PrinterIcon aria-hidden="true" />
                        Print
                    </ButtonLink>
                </div>
            )}

            {isOwner && <WaitingNotice collection={collection} />}

            {(canEdit(access) || canOnlyAdd(access)) && (
                <div className={isOwner ? "mt-6" : "mt-4"}>
                    <AddThings collection={collection} />
                </div>
            )}

            <VoteList
                place={{ collectionId: collection.id }}
                className="mt-6"
            />

            <div className="mt-6">
                <NewsLine count={news.count} />
                {things.length > 0 &&
                    (hasSteps ? (
                        <div className="mb-4">
                            <StepProgress
                                ticked={
                                    things.filter(({ placeId }) =>
                                        tickedPlaceIds.includes(placeId),
                                    ).length
                                }
                                all={things.length}
                                text={
                                    isOwner
                                        ? "Only you see your ticks. Everybody else ticks alone, too."
                                        : "Only you see your ticks."
                                }
                            />
                        </div>
                    ) : (
                        <p className="mb-2 text-muted-foreground tabular-nums">
                            {countOf(things.length, "thing")}
                        </p>
                    ))}
                {collection.followers > 0 && (
                    <p className="mb-2 flex items-center gap-2 text-muted-foreground tabular-nums">
                        <BellIcon aria-hidden="true" className="size-4" />
                        {collection.followers === 1
                            ? "1 person gets updates"
                            : `${collection.followers} people get updates`}
                    </p>
                )}
                <ThingList collection={collection} isNew={news.isNew} />
            </div>

            {isOwner ? (
                <OwnerComments collection={collection} />
            ) : (
                <Comments collectionId={collection.id} hasPeople />
            )}
        </>
    );
}

/** Nobody writes comments to themselves, so the box waits for the first person. */
function OwnerComments({ collection }: { collection: Collection }) {
    const access = useThingAccess(toAccessThing(collection));

    return (
        <Comments
            collectionId={collection.id}
            hasPeople={isOpenForPeople(access.data)}
        />
    );
}

function AddThings({ collection }: { collection: Collection }) {
    const { id, access } = collection;
    const isOwner = isMine(access);

    return (
        <>
            <OneBox collectionId={id} isOthers={!isOwner}>
                {canEdit(access) && <AddMenu collection={collection} />}
            </OneBox>
            {isOwner ? (
                <SeenAtOnce collection={collection} />
            ) : (
                <Hint icon={UsersIcon}>
                    What you add belongs to {access.owner?.name}. Everybody here
                    sees it with your name.
                </Hint>
            )}
        </>
    );
}

function SeenAtOnce({ collection }: { collection: Collection }) {
    return (
        useIsOpenForOthers(collection) && (
            <Hint icon={GlobeIcon}>Others see what you add at once.</Hint>
        )
    );
}

type HintProps = { icon: LucideIcon; children: React.ReactNode };

/** Below the box, so the user knows it before the first thing is there. */
function Hint({ icon: Icon, children }: HintProps) {
    return (
        <p className="mt-2.5 flex items-start gap-2 text-pretty text-muted-foreground">
            <Icon aria-hidden="true" className="mt-1 size-4 shrink-0" />
            <span>{children}</span>
        </p>
    );
}
