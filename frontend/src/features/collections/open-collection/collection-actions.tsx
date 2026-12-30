import { useState } from "react";
import { useRouter } from "next/navigation";
import {
    EllipsisIcon,
    HandIcon,
    ImageIcon,
    ListChecksIcon,
    PencilIcon,
    PrinterIcon,
    SearchIcon,
    Trash2Icon,
    UsersIcon,
} from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import {
    Menu,
    MenuContent,
    MenuItem,
    MenuLinkItem,
    MenuTrigger,
} from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { WorkRulesDialog } from "@/features/work/work-rules-dialog";
import { EditCollectionDialog } from "../collection-dialog";
import { inCollection } from "../describe-thing";
import { LookDialog } from "../look/look-dialog";
import {
    useChangeCollection,
    useDeleteCollection,
    useRestoreCollection,
} from "../mutations";
import type { Collection } from "../queries";

/** What the user can do with a whole collection. */
export function CollectionActions({ collection }: { collection: Collection }) {
    const router = useRouter();
    const [isEditing, setIsEditing] = useState(false);
    const [isLetting, setIsLetting] = useState(false);
    const [isChoosingLook, setIsChoosingLook] = useState(false);
    const change = useChangeCollection(collection.id);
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
                    <MenuLinkItem href={`/collections/${collection.id}/people`}>
                        <UsersIcon aria-hidden="true" />
                        People and history
                    </MenuLinkItem>
                    <MenuItem onClick={() => setIsEditing(true)}>
                        <PencilIcon aria-hidden="true" />
                        Edit name and description
                    </MenuItem>
                    <MenuItem onClick={() => setIsChoosingLook(true)}>
                        <ImageIcon aria-hidden="true" />
                        Cover and look
                    </MenuItem>
                    <MenuItem
                        onClick={() =>
                            change.mutate(
                                { hasSteps: !collection.hasSteps },
                                { onError: showProblem },
                            )
                        }
                    >
                        <ListChecksIcon aria-hidden="true" />
                        {collection.hasSteps
                            ? "Turn off steps"
                            : "Turn into steps"}
                    </MenuItem>
                    <MenuItem onClick={() => setIsLetting(true)}>
                        <HandIcon aria-hidden="true" />
                        Let people take things
                    </MenuItem>
                    <MenuLinkItem href={inCollection("/search", collection.id)}>
                        <SearchIcon aria-hidden="true" />
                        Search in this collection
                    </MenuLinkItem>
                    <MenuLinkItem href={`/collections/${collection.id}/print`}>
                        <PrinterIcon aria-hidden="true" />
                        Print or save as PDF
                    </MenuLinkItem>
                    <MenuItem
                        onClick={deleteCollection}
                        disabled={remove.isPending}
                    >
                        <Trash2Icon aria-hidden="true" />
                        Delete collection
                    </MenuItem>
                </MenuContent>
            </Menu>

            <WorkRulesDialog
                collectionId={collection.id}
                isOpen={isLetting}
                onClose={() => setIsLetting(false)}
            />
            <LookDialog
                collection={collection}
                isOpen={isChoosingLook}
                onClose={() => setIsChoosingLook(false)}
            />
            <EditCollectionDialog
                collection={collection}
                isOpen={isEditing}
                onClose={() => setIsEditing(false)}
            />
        </>
    );
}
