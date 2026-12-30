import { OneBox } from "@/features/one-box/one-box";
import { useGroups } from "@/features/groups/group-queries";
import { CollectionChoice } from "./collection-choice";

type SaveWordsProps = {
    text: string;
    collectionId?: string;
    onChooseCollection: (collectionId: string | undefined) => void;
};

/** Words from another app, in the same box as everywhere. */
export function SaveWords({
    text,
    collectionId,
    onChooseCollection,
}: SaveWordsProps) {
    const collections = useGroups("collection");
    // It can be in the trash since the last time.
    const collection = collections.data?.find(({ id }) => id === collectionId);

    return (
        <div className="flex flex-col gap-5">
            <CollectionChoice
                collectionId={collectionId}
                onChoose={onChooseCollection}
            />
            <OneBox start={text} collectionId={collection?.id} />
        </div>
    );
}
