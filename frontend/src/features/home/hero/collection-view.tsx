import { GlobeIcon } from "lucide-react";
import { type SampleItem, sampleCollection } from "../sample-data";
import { TaskRow } from "./task-row";
import type { TaskList } from "./use-task-list";
import { ItemRow, View, ViewGroup, ViewTitle } from "./view-parts";

/** Different things about one course, and the one link to all of them. */
export function CollectionView({ taskList }: { taskList: TaskList }) {
    const { name, link, sections } = sampleCollection;

    function toRow(item: SampleItem) {
        const task = taskList.tasks.find(({ title }) => title === item.title);

        return task ? (
            <TaskRow key={task.title} task={task} onToggle={taskList.toggle} />
        ) : (
            <ItemRow key={item.title} item={item} />
        );
    }

    return (
        <View>
            <ViewTitle detail="Shared">{name}</ViewTitle>

            <p className="flex items-center gap-3 rounded-lg bg-soft px-4 py-3 text-soft-foreground">
                <GlobeIcon aria-hidden="true" className="size-5 shrink-0" />
                <span className="min-w-0">
                    <span className="block truncate font-semibold">{link}</span>
                    <span className="block text-sm">
                        Everybody with the link can see this collection
                    </span>
                </span>
            </p>

            <div className="mt-6 flex flex-col gap-6">
                {sections.map(({ title, items }) => (
                    <ViewGroup key={title} title={title}>
                        {items.map(toRow)}
                    </ViewGroup>
                ))}
            </div>
        </View>
    );
}
