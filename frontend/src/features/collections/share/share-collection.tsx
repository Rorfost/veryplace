import { useState } from "react";
import { GlobeIcon, Share2Icon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { SwitchRow } from "@/components/switch-row";
import { Button } from "@/components/ui/button";
import { useAccount } from "@/features/account/session/login-watcher";
import { OpensDetails } from "@/features/sharing/analytics/opens-section";
import { ShareBox } from "@/features/sharing/box/share-box";
import { ShareWindow } from "@/features/sharing/box/share-window";
import { withIds } from "@/lib/api-path";
import { useChangeCollection } from "../mutations";
import { type Collection, collectionKey } from "../queries";
import { useCollectionSharing } from "./use-collection-sharing";

export const isOpenForOthers = ({ share }: Pick<Collection, "share">) =>
    share?.status === "ACTIVE";

/** The button on the page of a collection. It always says if other people can see it. */
export function ShareCollection({ collection }: { collection: Collection }) {
    const [isOpen, setIsOpen] = useState(false);
    const isShared = isOpenForOthers(collection);

    return (
        <>
            <Button
                variant={isShared ? "secondary" : "default"}
                aria-haspopup="dialog"
                onClick={() => setIsOpen(true)}
            >
                {isShared ? (
                    <GlobeIcon aria-hidden="true" />
                ) : (
                    <Share2Icon aria-hidden="true" />
                )}
                {isShared ? "Shared" : "Share"}
            </Button>

            <ShareWindow
                name={collection.name}
                isOpen={isOpen}
                onOpenChange={setIsOpen}
            >
                <CollectionShareBox collection={collection} />
            </ShareWindow>
        </>
    );
}

function CollectionShareBox({ collection }: { collection: Collection }) {
    const { id: collectionId, share } = collection;
    const actions = useCollectionSharing(collectionId);

    return (
        <ShareBox
            kind="collection"
            share={share}
            actions={actions}
            qrCodePath={withIds("/collections/{collectionId}/qr-code", {
                collectionId,
            })}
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
        </ShareBox>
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
