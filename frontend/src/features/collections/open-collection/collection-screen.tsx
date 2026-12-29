"use client";

import { BackLink } from "@/components/back-link";
import { MainHeading } from "@/components/main-heading";
import { LoadingIndicator } from "@/components/ui/spinner";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { countOf } from "@/lib/count-of";
import { type Collection, useCollection } from "../queries";
import { AddMenu } from "./add-menu";
import { CollectionActions } from "./collection-actions";
import { CollectionUploads } from "./collection-uploads";
import { ThingList } from "./thing-list";

/** One collection, with everything in it. */
export function CollectionScreen({ collectionId }: { collectionId: string }) {
    const collection = useCollection(collectionId);

    return (
        <div className="@container max-w-3xl">
            <BackLink href="/collections">Collections</BackLink>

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
    const { id, name, description, things } = collection;

    return (
        <>
            <div className="flex items-start justify-between gap-3">
                <MainHeading className="min-w-0 text-3xl wrap-anywhere md:text-4xl">
                    {name}
                </MainHeading>
                <CollectionActions collection={collection} />
            </div>

            {description && (
                <p
                    dir="auto"
                    className="mt-3 max-w-prose text-lg text-pretty wrap-anywhere whitespace-pre-line text-muted-foreground"
                >
                    {description}
                </p>
            )}

            <div className="mt-6 flex flex-wrap items-center gap-x-4 gap-y-3">
                <AddMenu collection={collection} />
                {things.length > 0 && (
                    <p className="text-muted-foreground tabular-nums">
                        {countOf(things.length, "thing")}
                    </p>
                )}
            </div>

            <CollectionUploads collectionId={id} />

            <div className="mt-6">
                <ThingList collection={collection} />
            </div>
        </>
    );
}
