import { useState } from "react";
import { type SampleTask, tasks as sampleTasks } from "../sample-data";

/** The tasks are the same in every view, so a task that is done in one is done in the others. */
export function useTaskList() {
    const [tasks, setTasks] = useState(sampleTasks);

    function toggle(title: string) {
        setTasks((current) =>
            current.map((task) =>
                task.title === title ? { ...task, isDone: !task.isDone } : task,
            ),
        );
    }

    function add(title: string) {
        const task: SampleTask = { title, when: "Today", isToday: true };

        // The title is the key of the row, so it can be in the list only once.
        setTasks((current) =>
            current.some((other) => other.title === title)
                ? current
                : [task, ...current],
        );
    }

    return { tasks, toggle, add };
}

export type TaskList = ReturnType<typeof useTaskList>;
