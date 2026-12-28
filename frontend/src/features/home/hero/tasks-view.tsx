import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { TaskRow } from "./task-row";
import { View, ViewGroup, ViewTitle } from "./view-parts";
import type { TaskList } from "./use-task-list";

export function TasksView({ taskList }: { taskList: TaskList }) {
    const { tasks, toggle, add } = taskList;
    const [title, setTitle] = useState("");

    const left = tasks.filter((task) => !task.isDone).length;

    const groups = [
        { name: "Today", tasks: tasks.filter((task) => task.isToday) },
        { name: "Later", tasks: tasks.filter((task) => !task.isToday) },
    ];

    return (
        <View>
            <ViewTitle
                detail={
                    <span aria-live="polite">
                        {left > 0 ? `${left} left` : "All done"}
                    </span>
                }
            >
                Tasks
            </ViewTitle>

            <form
                className="mb-7 flex gap-2"
                onSubmit={(event) => {
                    event.preventDefault();

                    if (title.trim() !== "") {
                        add(title.trim());
                        setTitle("");
                    }
                }}
            >
                <Input
                    aria-label="Name of a new example task"
                    placeholder="What do you need to do?"
                    autoComplete="off"
                    maxLength={60}
                    value={title}
                    onChange={(event) => setTitle(event.target.value)}
                />
                <Button type="submit">Add</Button>
            </form>

            <div className="flex flex-col gap-7">
                {groups.map((group) => (
                    <ViewGroup key={group.name} title={group.name}>
                        {group.tasks.map((task) => (
                            <TaskRow
                                key={task.title}
                                task={task}
                                onToggle={toggle}
                            />
                        ))}
                    </ViewGroup>
                ))}
            </div>
        </View>
    );
}
