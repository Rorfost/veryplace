import { cn } from "cn";
import { FilterPicker } from "./filter-picker";
import { type GroupFilter, openGroupFilter } from "./group-filter";
import type { FolderKind } from "./group-kinds";

type GroupFiltersProps = {
    folders: FolderKind;
    filter: GroupFilter;
    className?: string;
};

/** Chooses what a list shows: one folder, one tag, or both. */
export function GroupFilters({
    folders,
    filter,
    className,
}: GroupFiltersProps) {
    return (
        <div className={cn("grid grid-cols-2 gap-2", className)}>
            <FilterPicker
                kind={folders}
                chosenId={filter.folderId}
                onChoose={(folderId) =>
                    openGroupFilter({ ...filter, folderId })
                }
            />
            <FilterPicker
                kind="tag"
                chosenId={filter.tagId}
                onChoose={(tagId) => openGroupFilter({ ...filter, tagId })}
            />
        </div>
    );
}
