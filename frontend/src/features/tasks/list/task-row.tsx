import { cn } from "cn";
import type { Group } from "@/features/notes/groups/group-kinds";
import { SmallTags } from "@/features/notes/groups/small-tags";
import { toDayAndTime } from "@/lib/day-name";
import type { Task } from "../queries";
import { TaskCheckbox } from "../task-checkbox";
import { PlaceLink } from "../tasks-address";

type TaskRowProps = {
    task: Task;
    tags?: Group[];
    isOpen: boolean;
    /** When the list arrived, in milliseconds. */
    now: number;
};

/** One task in the list. */
export function TaskRow({ task, tags = [], isOpen, now }: TaskRowProps) {
    const { id, title, doneAt } = task;

    return (
        <li className="group flex items-start rounded-lg transition-colors duration-150 not-has-aria-current:hover:bg-muted/70 has-aria-current:bg-soft has-aria-current:text-soft-foreground motion-reduce:transition-none">
            <TaskCheckbox task={task} className="mt-3 ml-3" />

            <PlaceLink
                place={id}
                aria-current={isOpen ? "page" : undefined}
                className="min-h-11 min-w-0 flex-1 rounded-lg py-2.5 pr-3 pl-3 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring"
            >
                <span
                    dir="auto"
                    className={cn(
                        "line-clamp-2 font-medium wrap-anywhere decoration-1 transition-colors duration-200 motion-reduce:transition-none",
                        doneAt && "text-muted-foreground line-through",
                    )}
                >
                    {title}
                </span>

                {doneAt && (
                    <span className="mt-0.5 block text-sm text-muted-foreground">
                        Done {toDayAndTime(doneAt, now)}
                    </span>
                )}

                <SmallTags tags={tags} />
            </PlaceLink>
        </li>
    );
}
