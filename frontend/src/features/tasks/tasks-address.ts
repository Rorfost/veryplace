import { useSearchParams } from "next/navigation";
import { useChosenGroup } from "@/features/notes/groups/note-filter";
import { openChoices, placesOf } from "@/lib/screen-places";
import type { TaskFilter } from "./queries";

/** A place in the tasks: the ID of a task, or nothing for the list. */
export const { usePlace, openPlace, PlaceLink } = placesOf("/tasks");

/** Which tasks the list shows. It is in the address, so it is still there after a reload. */
export function useTaskFilter(): TaskFilter {
    const view = useSearchParams().get("view");

    return {
        view: view === "done" ? "DONE" : "OPEN",
        tagId: useChosenGroup("tag"),
    };
}

export const openFilter = ({ view, tagId }: TaskFilter) =>
    openChoices({
        view: view === "OPEN" ? undefined : view.toLowerCase(),
        tag: tagId,
    });
