import { useState } from "react";
import { FilterButton } from "@/components/filter-button";
import { EditGroupsDialog } from "./edit-groups-dialog";
import { type GroupKind, groupKinds } from "./group-kinds";
import { GroupPicker } from "./group-picker";
import { useGroups } from "./group-queries";

type FilterPickerProps = {
    kind: GroupKind;
    chosenId?: string;
    onChoose: (id?: string) => void;
};

/** Above a list. It shows only the things in one folder or with one tag. */
export function FilterPicker({ kind, chosenId, onChoose }: FilterPickerProps) {
    const { icon, word, all, title } = groupKinds[kind];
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
                    <FilterButton
                        icon={icon}
                        aria-label={`Show ${word}: ${chosen?.name ?? all}`}
                        isOn={chosenId !== undefined}
                    >
                        {chosen?.name ?? title}
                    </FilterButton>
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
