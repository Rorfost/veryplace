import { useState } from "react";
import { useRouter } from "next/navigation";
import { EllipsisIcon, PencilIcon, Trash2Icon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { EditCollectionDialog } from "../collection-dialog";
import { useDeleteCollection, useRestoreCollection } from "../mutations";
import type { Collection } from "../queries";

/** What the user can do with a whole collection. */
export function CollectionActions({ collection }: { collection: Collection }) {
    const router = useRouter();
    const [isEditing, setIsEditing] = useState(false);
    const remove = useDeleteCollection(collection.id);
    const restore = useRestoreCollection(collection.id);

    async function deleteCollection() {
        try {
            await remove.mutateAsync();
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        router.replace("/collections");
        toast.add({
            type: "success",
            title: "Collection deleted",
            description: "Everything that was in it is still there.",
            actionProps: {
                children: "Undo",
                onClick: () => restore.mutateAsync().catch(showProblem),
            },
        });
    }

    return (
        <>
            <Menu>
                <MenuTrigger
                    aria-label="More"
                    title="More"
                    render={
                        <Button
                            variant="ghost"
                            size="icon"
                            className="-mr-2 text-muted-foreground"
                        />
                    }
                >
                    <EllipsisIcon aria-hidden="true" />
                </MenuTrigger>

                <MenuContent align="end">
                    <MenuItem onClick={() => setIsEditing(true)}>
                        <PencilIcon aria-hidden="true" />
                        Edit name and description
                    </MenuItem>
                    <MenuItem
                        onClick={deleteCollection}
                        disabled={remove.isPending}
                    >
                        <Trash2Icon aria-hidden="true" />
                        Delete collection
                    </MenuItem>
                </MenuContent>
            </Menu>

            <EditCollectionDialog
                collection={collection}
                isOpen={isEditing}
                onClose={() => setIsEditing(false)}
            />
        </>
    );
}
