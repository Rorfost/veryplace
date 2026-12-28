import type { Metadata } from "next";
import { TasksScreen } from "@/features/tasks/tasks-screen";

export const metadata: Metadata = {
    title: "Tasks",
};

/**
 * All pages of the tasks are one screen, because the list stays next to the open task. The screen
 * reads the address by itself, so the pages below are empty.
 */
export default function TasksLayout({ children }: LayoutProps<"/tasks">) {
    return (
        <>
            <TasksScreen />
            {children}
        </>
    );
}
