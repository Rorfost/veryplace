import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { PopoverChoice } from "@/components/ui/popover";
import { addDays, nextMonday, shortDay } from "@/lib/calendar-day";
import type { Due } from "../queries";
import { FieldPopover } from "./field-popover";

/** While somebody types the year 2027, the input has the years 2, 20 and 202 for a moment. */
export const isPossibleDate = (date: string) => date >= "2000";

type DuePickerProps = {
    /** The button that opens it. */
    trigger: React.ReactElement;
    due: Due | null;
    /** The day where the user is. */
    today: string;
    onChoose: (due: Due | null) => void;
};

/** Chooses a day with one click, or any day and time. */
export const DuePicker = ({ trigger, ...props }: DuePickerProps) => (
    <FieldPopover trigger={trigger} label="Due date">
        {(close) => <DueChoices {...props} onClose={close} />}
    </FieldPopover>
);

type DueChoicesProps = Omit<DuePickerProps, "trigger"> & {
    onClose: () => void;
};

function DueChoices({ due, today, onChoose, onClose }: DueChoicesProps) {
    // The inputs also have values that are not a date yet.
    const [date, setDate] = useState(due?.date ?? "");
    const [time, setTime] = useState(due?.time ?? "");

    const tomorrow = addDays(today, 1);
    const monday = nextMonday(today);

    const quickDays = [
        { name: "Today", day: today, hint: shortDay(today) },
        { name: "Tomorrow", day: tomorrow, hint: shortDay(tomorrow) },
        { name: "Next week", day: monday, hint: shortDay(monday, true) },
    ];

    function change(date: string, time: string) {
        setDate(date);
        setTime(time);

        if (isPossibleDate(date)) {
            onChoose({ date, time: time || null });
        }
    }

    return (
        <>
            {quickDays.map(({ name, day, hint }) => (
                <PopoverChoice
                    key={name}
                    isChosen={due?.date === day}
                    hint={hint}
                    // The time stays, because the user chose it for a reason.
                    onClick={() =>
                        onChoose({ date: day, time: due?.time ?? null })
                    }
                >
                    {name}
                </PopoverChoice>
            ))}

            <div className="mt-1.5 grid grid-cols-2 gap-x-2 border-t px-1.5 pt-3 pb-1.5">
                <label className="flex min-w-0 flex-col gap-1 text-sm font-medium">
                    Day
                    <Input
                        type="date"
                        min="2000-01-01"
                        max="2999-12-31"
                        value={date}
                        onChange={({ target }) => change(target.value, time)}
                        className="px-2.5"
                    />
                </label>

                <label className="flex min-w-0 flex-col gap-1 text-sm font-medium">
                    Time
                    <Input
                        type="time"
                        value={time}
                        // A time alone means today.
                        onChange={({ target }) =>
                            change(date || today, target.value)
                        }
                        className="px-2.5"
                    />
                </label>
            </div>

            <div className="flex items-center justify-between px-1.5 pt-1 pb-1.5">
                <div className="flex gap-1">
                    {due && (
                        <Button
                            variant="ghost"
                            size="sm"
                            className="-ml-1 text-muted-foreground"
                            onClick={() => {
                                onChoose(null);
                                onClose();
                            }}
                        >
                            No date
                        </Button>
                    )}
                    {due?.time && (
                        <Button
                            variant="ghost"
                            size="sm"
                            className="text-muted-foreground"
                            onClick={() => change(due.date, "")}
                        >
                            No time
                        </Button>
                    )}
                </div>

                <Button size="sm" onClick={onClose}>
                    OK
                </Button>
            </div>
        </>
    );
}
