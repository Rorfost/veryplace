import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { PopoverChoice } from "@/components/ui/popover";
import type { TaskChange } from "../mutations";
import type { Task } from "../queries";
import { isPossibleDate } from "./due-picker";
import { FieldPopover } from "./field-popover";
import { reminderChoices } from "./reminder-text";

type ReminderPickerProps = {
    /** The button that opens it. */
    trigger: React.ReactElement;
    task: Task;
    onChoose: (reminder: TaskChange["reminder"]) => void;
};

/** Chooses when an email reminds the user. */
export function ReminderPicker({
    trigger,
    task,
    onChoose,
}: ReminderPickerProps) {
    return (
        <FieldPopover trigger={trigger} label="Reminder">
            {(close) => (
                <>
                    <PopoverChoice
                        isChosen={task.reminder === null}
                        onClick={() => onChoose(null)}
                    >
                        No reminder
                    </PopoverChoice>

                    {task.due &&
                        reminderChoices(task.due).map(
                            ({ kind, name, hint }) => (
                                <PopoverChoice
                                    key={kind}
                                    isChosen={task.reminder?.kind === kind}
                                    hint={hint}
                                    onClick={() => onChoose({ kind, at: null })}
                                >
                                    {name}
                                </PopoverChoice>
                            ),
                        )}

                    <CustomTime
                        reminder={task.reminder}
                        onChoose={onChoose}
                        onClose={close}
                    />
                </>
            )}
        </FieldPopover>
    );
}

type CustomTimeProps = {
    reminder: Task["reminder"];
    onChoose: ReminderPickerProps["onChoose"];
    onClose: () => void;
};

function CustomTime({ reminder, onChoose, onClose }: CustomTimeProps) {
    // The input also has values that are not a time yet.
    const [at, setAt] = useState(reminder?.at ?? "");

    return (
        <div className="mt-1.5 flex flex-col gap-3 border-t px-1.5 pt-3 pb-1.5">
            <label className="flex flex-col gap-1 text-sm font-medium">
                At another time
                <Input
                    type="datetime-local"
                    min="2000-01-01T00:00"
                    max="2999-12-31T23:59"
                    value={at}
                    onChange={({ target }) => {
                        setAt(target.value);

                        if (isPossibleDate(target.value)) {
                            onChoose({ kind: "CUSTOM", at: target.value });
                        }
                    }}
                    className="px-2.5"
                />
            </label>

            <Button size="sm" className="self-end" onClick={onClose}>
                OK
            </Button>
        </div>
    );
}
