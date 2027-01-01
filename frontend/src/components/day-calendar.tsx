import { useRef, useState } from "react";
import { cn } from "cn";
import { ChevronLeftIcon, ChevronRightIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { addDays, longDay } from "@/lib/calendar-day";

type DayCalendarProps = {
    /** The chosen days, such as "2027-01-31". */
    days: string[];
    /** The day where the user is. Older days cannot be chosen. */
    today: string;
    onChange: (days: string[]) => void;
};

const weekdays = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

/** Steps for the arrow keys, as in every calendar. */
const steps: Partial<Record<string, number>> = {
    ArrowLeft: -1,
    ArrowRight: 1,
    ArrowUp: -7,
    ArrowDown: 7,
};

const firstOf = (day: string) => `${day.slice(0, 7)}-01`;

/** All days of a month, and how many empty places are before the first one. */
function daysOf(month: string) {
    const next = firstOf(addDays(month, 31));
    const days = [];

    for (let day = month; day < next; day = addDays(day, 1)) {
        days.push(day);
    }

    const weekday = new Date(`${month}T00:00:00Z`).getUTCDay();

    return { days, before: (weekday + 6) % 7 };
}

/** A small month. A click chooses a day, and one more click takes it back. */
export function DayCalendar({ days, today, onChange }: DayCalendarProps) {
    const grid = useRef<HTMLDivElement>(null);
    const [month, setMonth] = useState(firstOf(days[0] ?? today));
    // Only one day is reachable with Tab. The arrow keys go to the others.
    const [active, setActive] = useState(days[0] ?? today);
    const shown = daysOf(month);
    const inTab = shown.days.includes(active)
        ? active
        : (shown.days.find((day) => day >= today) ?? month);

    function moveWithKeys(event: React.KeyboardEvent) {
        const step = steps[event.key];

        if (!step) {
            return;
        }

        event.preventDefault();
        const day = addDays(inTab, step);

        if (day < today) {
            return;
        }

        setActive(day);
        setMonth(firstOf(day));
        // The month with the new day has to be there first.
        requestAnimationFrame(() =>
            grid.current
                ?.querySelector<HTMLElement>(`[data-day="${day}"]`)
                ?.focus(),
        );
    }

    return (
        <div className="w-full max-w-sm">
            <div className="flex items-center justify-between">
                <Button
                    type="button"
                    variant="ghost"
                    size="icon"
                    aria-label="Month before"
                    disabled={month <= firstOf(today)}
                    onClick={() => setMonth(firstOf(addDays(month, -1)))}
                >
                    <ChevronLeftIcon aria-hidden="true" />
                </Button>
                <p aria-live="polite" className="font-semibold">
                    {new Date(`${month}T00:00:00Z`).toLocaleDateString(
                        "en-GB",
                        { timeZone: "UTC", month: "long", year: "numeric" },
                    )}
                </p>
                <Button
                    type="button"
                    variant="ghost"
                    size="icon"
                    aria-label="Month after"
                    onClick={() => setMonth(firstOf(addDays(month, 31)))}
                >
                    <ChevronRightIcon aria-hidden="true" />
                </Button>
            </div>

            <div
                aria-hidden="true"
                className="grid grid-cols-7 py-1 text-center text-sm text-muted-foreground"
            >
                {weekdays.map((name) => (
                    <span key={name}>{name}</span>
                ))}
            </div>

            <div
                ref={grid}
                role="group"
                aria-label="Days"
                onKeyDown={moveWithKeys}
                className="grid grid-cols-7 gap-y-1"
            >
                {shown.days.map((day, index) => {
                    const isChosen = days.includes(day);

                    return (
                        <button
                            key={day}
                            type="button"
                            data-day={day}
                            aria-label={longDay(day)}
                            aria-pressed={isChosen}
                            aria-current={day === today ? "date" : undefined}
                            disabled={day < today}
                            tabIndex={day === inTab ? 0 : -1}
                            style={
                                index === 0
                                    ? { gridColumnStart: shown.before + 1 }
                                    : undefined
                            }
                            onClick={() => {
                                setActive(day);
                                onChange(
                                    isChosen
                                        ? days.filter((other) => other !== day)
                                        : [...days, day].toSorted(),
                                );
                            }}
                            className={cn(
                                "grid h-control cursor-pointer place-items-center rounded-lg tabular-nums hover:bg-muted focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring disabled:cursor-default disabled:text-muted-foreground disabled:opacity-50 disabled:hover:bg-transparent",
                                day === today && "font-bold text-link",
                                isChosen &&
                                    "bg-primary font-semibold text-primary-foreground hover:bg-primary-hover",
                            )}
                        >
                            {Number(day.slice(8))}
                        </button>
                    );
                })}
            </div>
        </div>
    );
}
