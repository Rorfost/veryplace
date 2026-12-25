import { bookmarks, notes, sharedLinks } from "../sample-data";
import { TaskRow } from "./task-row";
import { ItemRow, View, ViewGroup, ViewTitle } from "./view-parts";
import type { TaskList } from "./use-task-list";

export function TodayView({ taskList }: { taskList: TaskList }) {
    return (
        <View>
            <ViewTitle>Good morning, Asha</ViewTitle>

            <div className="grid grid-cols-1 gap-x-12 gap-y-7 lg:grid-cols-2">
                <ViewGroup title="Due soon">
                    {taskList.tasks.slice(0, 4).map((task) => (
                        <TaskRow
                            key={task.title}
                            task={task}
                            onToggle={taskList.toggle}
                        />
                    ))}
                </ViewGroup>

                <ViewGroup title="Shared now">
                    {sharedLinks.slice(0, 4).map((item) => (
                        <ItemRow key={item.title} item={item} />
                    ))}
                </ViewGroup>

                <ViewGroup title="Recent notes">
                    {notes.slice(0, 3).map(({ title, edited }) => (
                        <ItemRow
                            key={title}
                            item={{ kind: "note", title, detail: edited }}
                        />
                    ))}
                </ViewGroup>

                <ViewGroup title="Saved to read">
                    {bookmarks.slice(0, 3).map(({ title, group }) => (
                        <ItemRow
                            key={title}
                            item={{ kind: "bookmark", title, detail: group }}
                        />
                    ))}
                </ViewGroup>
            </div>
        </View>
    );
}
