import { cn } from "cn";
import { FilterPicker } from "./filter-picker";
import { type GroupFilter, openGroupFilter } from "./group-filter";

type GroupFiltersProps = { filter: GroupFilter; className?: string };

/** Chooses what a list shows: one collection, one tag, or both. */
export function GroupFilters({ filter, className }: GroupFiltersProps) {
    return (
        <div className={cn("grid grid-cols-2 gap-2", className)}>
            <FilterPicker
                kind="collection"
                chosenId={filter.collectionId}
                onChoose={(collectionId) =>
                    openGroupFilter({ ...filter, collectionId })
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
