import { CalendarIcon, ShapesIcon } from "lucide-react";
import { FilterMenu } from "@/components/filter-menu";
import { itemIcons, nameOfKind, toItemKind } from "@/components/item-kinds";
import { FilterPicker } from "@/features/groups/filter-picker";
import type { SearchFilter } from "./queries";

const kinds = (
    [
        "COLLECTION",
        "NOTE",
        "TASK",
        "BOOKMARK",
        "FILE",
        "LINK",
        "TEXT",
        "SECRET",
    ] as const
).map((value) => {
    const kind = toItemKind(value);

    return { value, name: `${nameOfKind(kind)}s`, icon: itemIcons[kind] };
});

const periods = [
    { value: "WEEK", name: "Last 7 days" },
    { value: "MONTH", name: "Last 30 days" },
    { value: "YEAR", name: "Last year" },
] as const;

type SearchFiltersProps = {
    filter: SearchFilter;
    onChange: (filter: SearchFilter) => void;
};

export function SearchFilters({ filter, onChange }: SearchFiltersProps) {
    return (
        <div className="-mx-2.5 flex flex-wrap gap-1">
            <FilterMenu
                icon={ShapesIcon}
                title="Kind"
                all="All kinds"
                options={kinds}
                chosen={filter.kind}
                onChoose={(kind) => onChange({ ...filter, kind })}
            />
            <FilterMenu
                icon={CalendarIcon}
                title="Time"
                all="Any time"
                options={periods}
                chosen={filter.period}
                onChoose={(period) => onChange({ ...filter, period })}
            />
            <FilterPicker
                kind="collection"
                chosenId={filter.collectionId}
                onChoose={(collectionId) =>
                    onChange({ ...filter, collectionId })
                }
            />
        </div>
    );
}
