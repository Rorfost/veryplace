import { EllipsisIcon, Trash2Icon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { useDeleteTask, useRestoreTask } from "../mutations";
import { openPlace } from "../tasks-address";

type TaskActionsProps = {
    taskId: string;
    /** Before the task goes. So "Undo" also brings back the last words. */
    onDelete: () => void;
};

/** What the user can do with a whole task. */
export function TaskActions({ taskId, onDelete }: TaskActionsProps) {
    const remove = useDeleteTask(taskId);
    const restore = useRestoreTask(taskId);

    function deleteTask() {
        onDelete();

        remove.mutate(undefined, {
            onSuccess: () => {
                openPlace(undefined, { replace: true });

                toast.add({
                    type: "success",
                    title: "Task deleted",
                    actionProps: {
                        children: "Undo",
                        onClick: () => restore.mutateAsync().catch(showProblem),
                    },
                });
            },
            onError: showProblem,
        });
    }

    return (
        <Menu>
            <MenuTrigger
                aria-label="More"
                title="More"
                render={
                    <Button
                        variant="ghost"
                        size="icon"
                        className="text-muted-foreground pointer-fine:size-9"
                    />
                }
            >
                <EllipsisIcon aria-hidden="true" />
            </MenuTrigger>

            <MenuContent align="end">
                <MenuItem onClick={deleteTask} disabled={remove.isPending}>
                    <Trash2Icon aria-hidden="true" />
                    Delete task
                </MenuItem>
            </MenuContent>
        </Menu>
    );
}
