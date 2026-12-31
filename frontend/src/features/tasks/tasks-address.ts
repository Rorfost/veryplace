import { useSearchParams } from "next/navigation";
import { useChosenGroup } from "@/features/groups/group-filter";
import { openChoices, placesOf } from "@/lib/screen-places";
import { isPriority } from "./priorities";
import type { TaskFilter, View } from "./queries";

/** A place in the tasks: the ID of a task, or nothing for the list. */
export const { usePlace, openPlace, PlaceLink } = placesOf("/tasks");

/** The place of everything that the user does in collections. */
export const GIVEN = "given";

const VIEWS: View[] = ["OPEN", "TODAY", "UPCOMING", "OVERDUE", "DONE"];

/** Which tasks the list shows. It is in the address, so it is still there after a reload. */
export function useTaskFilter(): TaskFilter {
    const choices = useSearchParams();
    const view = choices.get("view")?.toUpperCase();
    const priority = choices.get("priority")?.toUpperCase();

    return {
        view: VIEWS.find((known) => known === view) ?? "OPEN",
        priority: isPriority(priority) ? priority : undefined,
        tagId: useChosenGroup("tag"),
    };
}

export const openFilter = ({ view, priority, tagId }: TaskFilter) =>
    openChoices({
        view: view === "OPEN" ? undefined : view.toLowerCase(),
        priority: priority?.toLowerCase(),
        tag: tagId,
    });
