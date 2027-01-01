import Link from "next/link";
import { FlagIcon } from "lucide-react";
import { FilterButton } from "@/components/filter-button";
import { FilterPicker } from "@/features/groups/filter-picker";
import { PriorityMenu } from "../fields/priority-menu";
import { findPriority } from "../priorities";
import type { TaskFilter } from "../queries";
import { openFilter } from "../tasks-address";

const views: { view: TaskFilter["view"]; name: string; address: string }[] = [
    { view: "OPEN", name: "Open", address: "/tasks" },
    { view: "TODAY", name: "Today", address: "/tasks?view=today" },
    { view: "UPCOMING", name: "Upcoming", address: "/tasks?view=upcoming" },
    { view: "OVERDUE", name: "Overdue", address: "/tasks?view=overdue" },
    { view: "DONE", name: "Done", address: "/tasks?view=done" },
];

/** Chooses which tasks the list shows. */
export function TaskFilters({ filter }: { filter: TaskFilter }) {
    const chosen = filter.priority && findPriority(filter.priority).name;

    return (
        <div className="mt-6 mb-4 flex flex-wrap items-center gap-x-6 gap-y-3 border-b">
            <nav
                aria-label="Which tasks"
                className="flex min-w-0 grow gap-3 text-sm @xs:gap-4 @xs:text-base @2xl:gap-6"
            >
                {views.map(({ view, name, address }) => (
                    <Link
                        key={view}
                        href={address}
                        prefetch={false}
                        // The address changes, but the page is the same.
                        onNavigate={(event) => {
                            event.preventDefault();
                            openFilter({ ...filter, view });
                        }}
                        aria-current={view === filter.view ? "page" : undefined}
                        className="-mb-px flex min-h-11 items-center rounded-t-sm border-b-2 border-transparent font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring aria-current:border-primary aria-current:text-foreground"
                    >
                        {name}
                    </Link>
                ))}
            </nav>

            <div className="order-first -mx-2.5 flex w-[calc(100%+1.25rem)] min-w-0 gap-1 @xl:order-none @xl:mr-0 @xl:w-auto">
                <PriorityMenu
                    all="All priorities"
                    chosen={filter.priority}
                    onChoose={(priority) => openFilter({ ...filter, priority })}
                    trigger={
                        <FilterButton
                            icon={FlagIcon}
                            aria-label={`Show priority: ${chosen ?? "All priorities"}`}
                            isOn={chosen !== undefined}
                        >
                            {chosen ?? "Priority"}
                        </FilterButton>
                    }
                />
                <FilterPicker
                    kind="tag"
                    chosenId={filter.tagId}
                    onChoose={(tagId) => openFilter({ ...filter, tagId })}
                />
            </div>
        </div>
    );
}
