import { useState } from "react";
import {
    CopyIcon,
    EllipsisIcon,
    PencilIcon,
    Share2Icon,
    Trash2Icon,
} from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { AddToCollectionDialog } from "@/features/collections/add-to-collection-dialog";
import { useDeleteBookmark, useRestoreBookmark } from "./mutations";
import type { Bookmark } from "./queries";
import { ShareBookmark } from "./share/share-bookmark";

const CollectionIcon = itemIcons.collection;

type BookmarkActionsProps = {
    bookmark: Bookmark;
    /** What the row shows. So screen readers can tell the menus apart. */
    name: string;
    onEdit: () => void;
};

/** What the user can do with one bookmark, besides opening it. */
export function BookmarkActions({
    bookmark: { id, url },
    name,
    onEdit,
}: BookmarkActionsProps) {
    const [isSharing, setIsSharing] = useState(false);
    const [isAdding, setIsAdding] = useState(false);
    const remove = useDeleteBookmark(id);
    const restore = useRestoreBookmark(id);

    async function copyAddress() {
        try {
            // Browsers have it only on a page with https.
            await navigator.clipboard.writeText(url);
            toast.add({ type: "success", title: "Address copied" });
        } catch {
            toast.add({ type: "error", title: "Address not copied" });
        }
    }

    async function deleteBookmark() {
        try {
            await remove.mutateAsync();
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        toast.add({
            type: "success",
            title: "Bookmark deleted",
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
                    aria-label={`More for ${name}`}
                    title="More"
                    render={
                        <Button
                            variant="ghost"
                            size="icon"
                            className="text-muted-foreground"
                        />
                    }
                >
                    <EllipsisIcon aria-hidden="true" />
                </MenuTrigger>

                <MenuContent align="end">
                    <MenuItem onClick={onEdit}>
                        <PencilIcon aria-hidden="true" />
                        Edit
                    </MenuItem>
                    <MenuItem onClick={() => setIsAdding(true)}>
                        <CollectionIcon aria-hidden="true" />
                        Add to collection
                    </MenuItem>
                    <MenuItem onClick={() => setIsSharing(true)}>
                        <Share2Icon aria-hidden="true" />
                        Share
                    </MenuItem>
                    <MenuItem onClick={copyAddress}>
                        <CopyIcon aria-hidden="true" />
                        Copy address
                    </MenuItem>
                    <MenuItem
                        onClick={deleteBookmark}
                        disabled={remove.isPending}
                    >
                        <Trash2Icon aria-hidden="true" />
                        Delete
                    </MenuItem>
                </MenuContent>
            </Menu>

            <AddToCollectionDialog
                things={[{ kind: "BOOKMARK", id }]}
                isOpen={isAdding}
                onOpenChange={setIsAdding}
            />

            <ShareBookmark
                url={url}
                name={name}
                isOpen={isSharing}
                onOpenChange={setIsSharing}
            />
        </>
    );
}
