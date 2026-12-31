import { ChevronDownIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { GroupPicker } from "@/features/groups/group-picker";
import { useGroups } from "@/features/groups/group-queries";

const CollectionIcon = itemIcons.collection;

type CollectionChoiceProps = {
    collectionId?: string;
    onChoose: (collectionId: string | undefined) => void;
};

/** Where the new thing goes. */
export function CollectionChoice({
    collectionId,
    onChoose,
}: CollectionChoiceProps) {
    const collections = useGroups("collection");
    const chosen = collections.data?.find(({ id }) => id === collectionId);

    return (
        <GroupPicker
            kind="collection"
            none="No collection"
            chosen={chosen ? [chosen.id] : []}
            onChoose={([id]) => onChoose(id)}
            trigger={
                <Button
                    variant="outline"
                    aria-label={`Collection: ${chosen?.name ?? "none"}`}
                    className="w-full justify-start font-normal"
                >
                    <CollectionIcon aria-hidden="true" />
                    <span
                        dir="auto"
                        className="min-w-0 flex-1 truncate text-left"
                    >
                        {chosen?.name ?? "No collection"}
                    </span>
                    <ChevronDownIcon aria-hidden="true" />
                </Button>
            }
        />
    );
}
