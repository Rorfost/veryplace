import type { Task } from "../queries";

export type TaskGroup = { name: string; isLate?: boolean; tasks: Task[] };

/** Puts the open tasks below headings. A heading without tasks is not there. */
export function groupByDay(tasks: Task[], today: string): TaskGroup[] {
    const withDay = (fits: (day: string) => boolean) =>
        tasks.filter(({ due }) => due && fits(due.date));

    return [
        {
            name: "Overdue",
            isLate: true,
            tasks: withDay((day) => day < today),
        },
        { name: "Today", tasks: withDay((day) => day === today) },
        { name: "Upcoming", tasks: withDay((day) => day > today) },
        { name: "No date", tasks: tasks.filter(({ due }) => !due) },
    ].filter(({ tasks }) => tasks.length > 0);
}
