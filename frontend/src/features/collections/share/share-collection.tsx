import { useState } from "react";
import Link from "next/link";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { useHasOpenLink } from "@/features/access/links/queries";
import { useThingAccess, isOpenForPeople } from "@/features/access/queries";
import { ShareButton } from "@/features/access/share-button";
import { ThingShareBox } from "@/features/access/thing-share-box";
import { useAccount } from "@/features/account/session/login-watcher";
import { PublishSwitch } from "@/features/community/publishing/publish-switch";
import { usePublication } from "@/features/community/publishing/queries";
import { OpensDetails } from "@/features/sharing/analytics/opens-section";
import { ShareWindow } from "@/features/sharing/box/share-window";
import { withIds } from "@/lib/api-path";
import { CollectPart } from "../collecting/collect-part";
import { SurprisePart } from "../collecting/surprise-part";
import { useChangeCollection } from "../mutations";
import { type Collection, collectionKey } from "../queries";
import { useCollectionSharing } from "./use-collection-sharing";

/** The one in the share box, because only this one is on the page. */
export const hasOpenLink = ({ share }: Pick<Collection, "share">) =>
    share?.status === "ACTIVE";

/** With its link, or because the owner added somebody. */
export function useIsOpenForOthers(collection: Collection) {
    const thing = toAccessThing(collection);
    const access = useThingAccess(thing);
    const hasLink = useHasOpenLink(thing, collection.share);

    return hasLink || isOpenForPeople(access.data);
}

export const toAccessThing = ({ id }: Collection) => ({
    kind: "COLLECTION" as const,
    itemId: id,
});

/** The button on the page of a collection. It always says if other people can see it. */
export function ShareCollection({ collection }: { collection: Collection }) {
    const [isOpen, setIsOpen] = useState(false);
    const hasLink = useHasOpenLink(toAccessThing(collection), collection.share);

    return (
        <>
            <ShareButton
                isShared={useIsOpenForOthers(collection)}
                hasLink={hasLink}
                onClick={() => setIsOpen(true)}
            />

            <ShareWindow
                name={collection.name}
                isOpen={isOpen}
                onOpenChange={setIsOpen}
            >
                <CollectionShareBox collection={collection} />
                <Link
                    href={`/collections/${collection.id}/people`}
                    className="inline-flex min-h-control w-fit items-center rounded-sm text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
                >
                    People and history
                </Link>
            </ShareWindow>
        </>
    );
}

export function CollectionShareBox({ collection }: { collection: Collection }) {
    const { id: collectionId, share } = collection;
    const actions = useCollectionSharing(collectionId);
    const isPublished = usePublication(collectionId).data?.isPublished ?? false;

    return (
        <ThingShareBox
            thing={toAccessThing(collection)}
            kind="collection"
            share={share}
            isAlwaysOnProfile={isPublished}
            actions={actions}
            qrCodePath={withIds("/collections/{collectionId}/qr-code", {
                collectionId,
            })}
            more={
                <>
                    {(share || isPublished) && (
                        <PublishSwitch collectionId={collectionId} />
                    )}
                    <CollectPart collectionId={collectionId} />
                    <SurprisePart
                        collectionId={collectionId}
                        share={share}
                        actions={actions}
                    />
                </>
            }
        >
            {share && (
                <>
                    <OpensDetails
                        kind="collection"
                        item={share}
                        itemKey={collectionKey(collectionId)}
                        path={withIds("/collections/{collectionId}/analytics", {
                            collectionId,
                        })}
                    />
                    <div className="mt-2">
                        <OwnerSwitch collection={collection} />
                    </div>
                </>
            )}
        </ThingShareBox>
    );
}

/** Off for a new collection, because the name of a person is private too. */
function OwnerSwitch({ collection }: { collection: Collection }) {
    const { name, username } = useAccount();
    const change = useChangeCollection(collection.id);

    const isOn = change.isPending
        ? change.variables.showsOwner!
        : collection.showsOwner;

    return (
        <SwitchRow
            title="Show my name"
            text={`Visitors read “Shared by ${name}”${username ? ` and @${username}` : ""}. They never see your email.`}
            isOn={isOn}
            onChange={(showsOwner) =>
                change.mutate({ showsOwner }, { onError: showProblem })
            }
        />
    );
}
