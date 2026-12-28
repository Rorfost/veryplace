import { useState } from "react";
import { PlusIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Spinner } from "@/components/ui/spinner";
import { useAddTask } from "../mutations";
import type { TaskFilter } from "../queries";

/** The same limit as in the backend. */
const MAX_LENGTH = 200;

/** Adds one task after the other. A new task gets the tag of the list, so it does not disappear. */
export function NewTask({ filter }: { filter: TaskFilter }) {
    const add = useAddTask();
    const [typed, setTyped] = useState("");

    if (filter.view === "DONE") {
        return null;
    }

    async function save(event: React.FormEvent) {
        event.preventDefault();
        const title = typed.trim();

        if (!title) {
            return;
        }

        // The user can already write the next one.
        setTyped("");

        try {
            await add.mutateAsync({
                title,
                tagIds: filter.tagId ? [filter.tagId] : [],
            });
        } catch (error) {
            setTyped((next) => next || title);
            showProblem(error as Error);
        }
    }

    const Icon = add.isPending ? Spinner : PlusIcon;

    return (
        <form onSubmit={save} className="relative mt-6">
            <Icon
                aria-hidden="true"
                className="pointer-events-none absolute top-1/2 left-3.5 size-5 -translate-y-1/2 text-muted-foreground"
            />
            <Input
                dir="auto"
                aria-label="Add a task"
                placeholder="Add a task"
                autoComplete="off"
                enterKeyHint="done"
                maxLength={MAX_LENGTH}
                value={typed}
                onChange={({ target }) => setTyped(target.value)}
                className="h-13 pr-20 pl-11"
            />

            {typed.trim() && (
                <Button
                    type="submit"
                    size="sm"
                    className="absolute top-1/2 right-2 -translate-y-1/2 active:-translate-y-1/2 motion-safe:animate-appear"
                >
                    Add
                </Button>
            )}
        </form>
    );
}
