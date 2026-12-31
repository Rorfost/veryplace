import { useState } from "react";
import { FilterButton } from "@/components/filter-button";
import { EditTagsDialog } from "./edit-tags-dialog";
import { type GroupKind, groupKinds } from "./group-kinds";
import { GroupPicker } from "./group-picker";
import { useGroups } from "./group-queries";

type FilterPickerProps = {
    kind: GroupKind;
    chosenId?: string;
    onChoose: (id?: string) => void;
};

/** Above a list. It shows only the things in one collection or with one tag. */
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
                onEdit={kind === "tag" ? () => setIsEditing(true) : undefined}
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

            <EditTagsDialog
                isOpen={isEditing}
                onClose={() => setIsEditing(false)}
            />
        </>
    );
}
