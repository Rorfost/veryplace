import { useState } from "react";
import { ChevronDownIcon } from "lucide-react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import type { NoteFilter } from "../queries";
import { EditGroupsDialog } from "./edit-groups-dialog";
import { type GroupKind, groupKinds } from "./group-kinds";
import { GroupPicker } from "./group-picker";
import { useGroups } from "./group-queries";
import { openFilter } from "./note-filter";

/** Chooses which notes the list shows: one folder, one tag, or both. */
export function NoteFilters({ filter }: { filter: NoteFilter }) {
    return (
        <div className="grid grid-cols-2 gap-2">
            <FilterPicker
                kind="folder"
                chosenId={filter.folderId}
                onChoose={(folderId) => openFilter({ ...filter, folderId })}
            />
            <FilterPicker
                kind="tag"
                chosenId={filter.tagId}
                onChoose={(tagId) => openFilter({ ...filter, tagId })}
            />
        </div>
    );
}

type FilterPickerProps = {
    kind: GroupKind;
    chosenId?: string;
    onChoose: (id?: string) => void;
};

function FilterPicker({ kind, chosenId, onChoose }: FilterPickerProps) {
    const { icon: Icon, all, title } = groupKinds[kind];
    const groups = useGroups(kind);
    const [isEditing, setIsEditing] = useState(false);

    const chosen = groups.data?.find(({ id }) => id === chosenId);
    return (
        <>
            <GroupPicker
                kind={kind}
                none={all}
                chosen={chosenId ? [chosenId] : []}
                onChoose={([id]) => onChoose(id)}
                onEdit={() => setIsEditing(true)}
                trigger={
                    <Button
                        variant="outline"
                        aria-label={`Show ${kind}: ${chosen?.name ?? all}`}
                        className={cn(
                            "min-w-0 justify-start gap-1.5 px-2.5 text-sm font-medium",
                            chosenId &&
                                "border-transparent bg-soft text-soft-foreground not-data-disabled:hover:border-transparent not-data-disabled:hover:bg-soft",
                        )}
                    >
                        <Icon aria-hidden="true" className="size-4" />
                        <span dir="auto" className="min-w-0 truncate">
                            {chosen?.name ?? title}
                        </span>
                        <ChevronDownIcon
                            aria-hidden="true"
                            className="ml-auto size-4 opacity-70"
                        />
                    </Button>
                }
            />

            <EditGroupsDialog
                kind={kind}
                isOpen={isEditing}
                onClose={() => setIsEditing(false)}
            />
        </>
    );
}
