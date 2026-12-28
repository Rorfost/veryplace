import { FolderIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import type { FolderKind } from "./group-kinds";
import { GroupPicker } from "./group-picker";
import { useGroups } from "./group-queries";
import { quietButton } from "./tag-picker";

type FolderPickerProps = {
    kind: FolderKind;
    folderId: string | null;
    onChoose: (folderId: string | null) => void;
};

/** Shows the folder of a thing, and moves it to another one. */
export function FolderPicker({ kind, folderId, onChoose }: FolderPickerProps) {
    const folders = useGroups(kind);

    // One that was deleted on another device is not in this list anymore.
    const folder = folders.data?.find(({ id }) => id === folderId);

    return (
        <GroupPicker
            kind={kind}
            none="No folder"
            chosen={folder ? [folder.id] : []}
            onChoose={([id = null]) => onChoose(id)}
            trigger={
                <Button
                    variant="ghost"
                    aria-label={
                        folder ? `Folder: ${folder.name}` : "Move to a folder"
                    }
                    className={quietButton}
                >
                    <FolderIcon aria-hidden="true" className="size-4" />
                    <span dir="auto" className="min-w-0 truncate">
                        {folder?.name ?? "Folder"}
                    </span>
                </Button>
            }
        />
    );
}
