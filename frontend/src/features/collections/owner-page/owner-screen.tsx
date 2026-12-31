"use client";

import { BackLink } from "@/components/back-link";
import { MainHeading } from "@/components/main-heading";
import { PageSection } from "@/components/page-section";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useCloseForOthers } from "@/features/access/mutations";
import { isMine } from "@/features/access/own-thing";
import { useThingAccess } from "@/features/access/queries";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { type Collection, useCollection } from "../queries";
import {
    CollectionShareBox,
    toAccessThing,
    useIsOpenForOthers,
} from "../share/share-collection";
import { HistoryList } from "./history-list";

/** Where the owner of a collection manages everything about the other people. */
export function OwnerScreen({ collectionId }: { collectionId: string }) {
    const collection = useCollection(collectionId);

    return (
        <div className="@container">
            <BackLink href={`/collections/${collectionId}`}>
                {collection.data?.name ?? "Collection"}
            </BackLink>

            <MainHeading className="text-3xl md:text-4xl">
                People and history
            </MainHeading>

            <div className="mt-8">
                {collection.isPending && (
                    <LoadingIndicator>
                        Loading your collection…
                    </LoadingIndicator>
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

                {collection.data &&
                    (isMine(collection.data.access) ? (
                        <OwnerParts collection={collection.data} />
                    ) : (
                        <p className="max-w-prose text-pretty text-muted-foreground">
                            Only the owner of this collection can see this page.
                        </p>
                    ))}
            </div>
        </div>
    );
}

function OwnerParts({ collection }: { collection: Collection }) {
    const access = useThingAccess(toAccessThing(collection));
    const isClosed = access.data?.isClosed ?? false;

    return (
        <div className="flex flex-col gap-12">
            <PageSection
                title="Who can open it"
                help="Add people, or share one link. You can change your mind at any time."
            >
                {/* While it is closed, the switch below says everything. */}
                {!isClosed && <CollectionShareBox collection={collection} />}
                <CloseSwitch collection={collection} isClosed={isClosed} />
            </PageSection>

            <PageSection
                title="History"
                help="Who added, changed or took out something. Only you see it."
            >
                <HistoryList collectionId={collection.id} />
            </PageSection>
        </div>
    );
}

type CloseSwitchProps = { collection: Collection; isClosed: boolean };

/** Nothing to close, nothing to see. */
function CloseSwitch({ collection, isClosed }: CloseSwitchProps) {
    const close = useCloseForOthers();
    const isOpenForOthers = useIsOpenForOthers(collection);

    if (!isClosed && !isOpenForOthers) {
        return null;
    }

    return (
        <div className={isClosed ? "max-w-xl" : "mt-8 max-w-xl border-t pt-6"}>
            <SwitchRow
                title="Close for everybody else"
                text={
                    isClosed
                        ? "Only you can open this collection now. Its people and its link are saved, so they work again as soon as you open it."
                        : "Stops the link and the access of all people, for example while you tidy up. Nothing is lost."
                }
                isOn={close.isPending ? close.variables.isClosed : isClosed}
                onChange={(isClosed) =>
                    close.mutate(
                        { ...toAccessThing(collection), isClosed },
                        { onError: showProblem },
                    )
                }
            />
        </div>
    );
}
