import type { NoteFilter } from "../queries";
import { FilterPicker } from "./filter-picker";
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
