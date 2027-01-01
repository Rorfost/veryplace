"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { GlobeIcon, PlusIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons } from "@/components/item-kinds";
import { LoadingProblem } from "@/components/loading-problem";
import { PageHeading } from "@/components/page-heading";
import { RowLink } from "@/components/row-link";
import { Button } from "@/components/ui/button";
import { LoadingIndicator } from "@/components/ui/spinner";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { toDayName } from "@/lib/day-name";
import { NewCollectionDialog } from "./collection-dialog";
import { describeContent } from "./describe-thing";
import { type CollectionPreview, useCollections } from "./queries";
import { ReadyStartDialog } from "./ready-starts/ready-start-dialog";
import { ReadyStartList } from "./ready-starts/ready-start-list";
import type { ReadyStart } from "./ready-starts/use-ready-starts";

/** All collections of the user. */
export function CollectionsScreen() {
    const router = useRouter();
    const isEmpty = useCollections().data?.length === 0;
    const [isCreating, setIsCreating] = useState(false);

    const [isStarting, setIsStarting] = useState(false);
    const [example, setExample] = useState<ReadyStart>();

    function startFrom(example?: ReadyStart) {
        setExample(example);
        setIsStarting(true);
    }

    return (
        <div className="@container max-w-4xl">
            <div className="flex flex-wrap items-center justify-between gap-4">
                <PageHeading>Collections</PageHeading>
                <div className="flex flex-wrap gap-3">
                    {/* An empty page has the examples itself. */}
                    {!isEmpty && (
                        <Button variant="outline" onClick={() => startFrom()}>
                            Start from an example
                        </Button>
                    )}
                    <Button onClick={() => setIsCreating(true)}>
                        <PlusIcon aria-hidden="true" />
                        New collection
                    </Button>
                </div>
            </div>

            <div className="mt-6">
                <CollectionList onChooseExample={startFrom} />
            </div>

            <NewCollectionDialog
                isOpen={isCreating}
                onClose={() => setIsCreating(false)}
                onCreated={({ id }) => router.push(`/collections/${id}`)}
            />
            <ReadyStartDialog
                isOpen={isStarting}
                onClose={() => setIsStarting(false)}
                chosen={example}
                onChoose={setExample}
            />
        </div>
    );
}

type CollectionListProps = { onChooseExample: (example: ReadyStart) => void };

function CollectionList({ onChooseExample }: CollectionListProps) {
    const collections = useCollections();

    if (collections.isPending) {
        return <LoadingIndicator>Loading your collections…</LoadingIndicator>;
    }

    if (collections.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load your collections"
                message={collections.error.message}
                loading={collections.isFetching}
                onTryAgain={() => collections.refetch()}
            />
        );
    }

    if (collections.data?.length === 0) {
        return (
            <div className="flex flex-col gap-8">
                <NoItemsYet text="Put everything about one topic together: notes, files, websites and tasks. Start with an empty collection, or with one of these examples." />
                <div className="max-w-xl">
                    <ReadyStartList onChoose={onChooseExample} />
                </div>
            </div>
        );
    }

    return (
        <ul>
            {collections.data?.map((collection) => (
                <CollectionRow
                    key={collection.id}
                    collection={collection}
                    now={collections.dataUpdatedAt}
                />
            ))}
        </ul>
    );
}

type CollectionRowProps = {
    collection: CollectionPreview;
    /** When the list arrived, in milliseconds. */
    now: number;
};

function CollectionRow({ collection, now }: CollectionRowProps) {
    const { id, name, description, changedAt, things, isShared } = collection;

    return (
        <li className="relative -mx-3 flex items-start gap-3.5 rounded-lg px-3 py-3 transition-colors duration-150 not-last:after:absolute not-last:after:inset-x-3 not-last:after:bottom-0 not-last:after:border-b not-last:after:border-border hover:bg-muted/60 motion-reduce:transition-none">
            <IconBox icon={itemIcons.collection} />

            <div className="min-w-0 flex-1">
                <RowLink href={`/collections/${id}`}>
                    <span dir="auto" className="line-clamp-2">
                        {name}
                    </span>
                </RowLink>

                {description && (
                    <p
                        dir="auto"
                        className="line-clamp-2 wrap-anywhere text-muted-foreground"
                    >
                        {description}
                    </p>
                )}

                <p className="mt-0.5 flex flex-wrap gap-x-4 text-sm text-muted-foreground tabular-nums">
                    <span>{describeContent(things)}</span>
                    {isShared && (
                        <span className="flex items-center gap-1.5">
                            <GlobeIcon
                                aria-hidden="true"
                                className="size-3.5"
                            />
                            Shared
                        </span>
                    )}
                    <time dateTime={changedAt}>
                        {toDayName(changedAt, now)}
                    </time>
                </p>
            </div>
        </li>
    );
}
