"use client";

import { GlobeIcon } from "lucide-react";
import { BackLink } from "@/components/back-link";
import { isMine } from "@/features/access/own-thing";
import { SharedBy } from "@/features/access/shared-by";
import { MainHeading } from "@/components/main-heading";
import { LoadingIndicator } from "@/components/ui/spinner";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { OneBox } from "@/features/one-box/one-box";
import { countOf } from "@/lib/count-of";
import { type Collection, useCollection } from "../queries";
import { ShareCollection, useIsOpenForOthers } from "../share/share-collection";
import { StepProgress } from "../steps/step-progress";
import { AddMenu } from "./add-menu";
import { CollectionActions } from "./collection-actions";
import { ThingList } from "./thing-list";

/** One collection, with everything in it. */
export function CollectionScreen({ collectionId }: { collectionId: string }) {
    const collection = useCollection(collectionId);

    return (
        <div className="@container max-w-3xl">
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

    return (
        <>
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

            <div className="mt-6">
                {isOwner ? (
                    <AddThings collection={collection} />
                ) : (
                    <SharedBy access={access} />
                )}
            </div>

            <div className="mt-6">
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
                <ThingList collection={collection} />
            </div>
        </>
    );
}

function AddThings({ collection }: { collection: Collection }) {
    return (
        <>
            <OneBox collectionId={collection.id}>
                <AddMenu collection={collection} />
            </OneBox>
            {useIsOpenForOthers(collection) && (
                <p className="mt-2.5 flex items-start gap-2 text-sm text-pretty text-muted-foreground">
                    <GlobeIcon
                        aria-hidden="true"
                        className="mt-0.5 size-4 shrink-0"
                    />
                    Other people see what you add at once. To hide one thing,
                    choose “Keep private” in its menu.
                </p>
            )}
        </>
    );
}
