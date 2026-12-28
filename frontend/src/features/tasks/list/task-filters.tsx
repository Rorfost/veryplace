import Link from "next/link";
import { FilterPicker } from "@/features/notes/groups/filter-picker";
import type { TaskFilter } from "../queries";
import { openFilter } from "../tasks-address";

const views: { view: TaskFilter["view"]; name: string; address: string }[] = [
    { view: "OPEN", name: "Open", address: "/tasks" },
    { view: "DONE", name: "Done", address: "/tasks?view=done" },
];

/** Chooses which tasks the list shows. */
export function TaskFilters({ filter }: { filter: TaskFilter }) {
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
                        className="-mb-px flex min-h-12 items-center rounded-t-sm border-b-2 border-transparent font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring aria-current:border-primary aria-current:text-foreground"
                    >
                        {name}
                    </Link>
                ))}
            </nav>

            <div className="order-first flex w-full min-w-0 gap-2 @xl:order-none @xl:w-auto @xl:pb-2">
                <FilterPicker
                    kind="tag"
                    chosenId={filter.tagId}
                    onChoose={(tagId) => openFilter({ ...filter, tagId })}
                />
            </div>
        </div>
    );
}
