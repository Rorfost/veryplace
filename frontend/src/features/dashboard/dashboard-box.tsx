import { useState } from "react";
import { ChevronDownIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { GroupPicker } from "@/features/groups/group-picker";
import { useGroups } from "@/features/groups/group-queries";
import { quietButton } from "@/features/groups/tag-picker";
import { OneBox } from "@/features/one-box/one-box";

const CollectionIcon = itemIcons.collection;

/** The one box, with a choice where everything goes. */
export function DashboardBox() {
    const [collectionId, setCollectionId] = useState<string>();
    const collections = useGroups("collection");
    const collection = collections.data?.find(({ id }) => id === collectionId);

    return (
        <OneBox collectionId={collection?.id}>
            <GroupPicker
                kind="collection"
                none="No collection"
                chosen={collection ? [collection.id] : []}
                onChoose={([id]) => setCollectionId(id)}
                trigger={
                    <Button
                        variant="ghost"
                        aria-label={`Collection: ${collection?.name ?? "none"}`}
                        className={quietButton}
                    >
                        <CollectionIcon aria-hidden="true" className="size-4" />
                        <span dir="auto" className="min-w-0 truncate">
                            {collection?.name ?? "Collection"}
                        </span>
                        <ChevronDownIcon
                            aria-hidden="true"
                            className="size-4"
                        />
                    </Button>
                }
            />
        </OneBox>
    );
}
