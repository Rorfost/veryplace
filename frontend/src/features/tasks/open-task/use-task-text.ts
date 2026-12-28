import { useEffect, useEffectEvent, useRef, useState } from "react";
import { type TaskChange, useChangeTask } from "../mutations";
import type { Task } from "../queries";

type TaskText = { title: string; description: string };

const WAIT_AFTER_LAST_LETTER = 800;

/** The title and the description of an open task. They save by themselves after a short pause. */
export function useTaskText(task: Task) {
    const { mutate, isPending, isError } = useChangeTask(task.id);

    // What the user sees. It stays until the user leaves the text, so nothing changes under the cursor.
    const [typed, setTyped] = useState<Partial<TaskText>>({});
    const isWriting = useRef(false);

    /** What VeryPlace does not have yet. */
    const unsaved = useRef<Partial<TaskText>>({});
    const timer = useRef<ReturnType<typeof setTimeout>>(undefined);

    function write(change: Partial<TaskText>) {
        setTyped((old) => ({ ...old, ...change }));
        unsaved.current = { ...unsaved.current, ...change };

        clearTimeout(timer.current);
        timer.current = setTimeout(saveNow, WAIT_AFTER_LAST_LETTER);
    }

    function saveNow() {
        const sent = unsaved.current;
        const change = toChange(sent);

        clearTimeout(timer.current);
        unsaved.current = {};

        if (isEmpty(change)) {
            return;
        }

        mutate(change, {
            onSuccess: showSaved,
            onError: () => {
                // The next change or the next click tries again.
                unsaved.current = { ...sent, ...unsaved.current };
            },
        });
    }

    /** From now on, the user sees what VeryPlace has. An empty title gets its old text back. */
    function showSaved() {
        if (!isWriting.current && isEmpty(unsaved.current)) {
            setTyped({});
        }
    }

    function startWriting() {
        isWriting.current = true;
    }

    function stopWriting() {
        isWriting.current = false;

        if (isEmpty(toChange(unsaved.current)) && !isPending) {
            unsaved.current = {};
            showSaved();
        } else {
            saveNow();
        }
    }

    function toStatus(): "saved" | "saving" | "not saved" {
        if (isPending) {
            return "saving";
        }

        if (isError) {
            return "not saved";
        }

        const { title = task.title, description = task.description } =
            toChange(typed);
        const isSaved =
            title === task.title && description === task.description;

        return isSaved ? "saved" : "saving";
    }

    // Also when the user opens another task or closes the page.
    const saveBeforeLeaving = useEffectEvent(saveNow);

    useEffect(() => {
        const leave = () => saveBeforeLeaving();
        document.addEventListener("visibilitychange", leave);

        return () => {
            document.removeEventListener("visibilitychange", leave);
            leave();
        };
    }, []);

    return {
        title: typed.title ?? task.title,
        description: typed.description ?? task.description ?? "",
        status: toStatus(),
        write,
        saveNow,
        startWriting,
        stopWriting,
    };
}

/** A task always needs a title, so an empty one is never saved. */
function toChange({ title, description }: Partial<TaskText>): TaskChange {
    return {
        ...(title?.trim() && { title: title.trim() }),
        ...(description !== undefined && {
            description: description.trim() || null,
        }),
    };
}

const isEmpty = (values: object) => Object.keys(values).length === 0;
