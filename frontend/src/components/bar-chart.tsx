import { type PointerEvent, useState } from "react";
import { cn } from "cn";
import {
    type Bar,
    type DayValue,
    toBarName,
    toBars,
    toChartTop,
    toOneValue,
    toShortDay,
    type WeekValue,
} from "@/lib/bars";
import { MoreDetails } from "./more-details";

type BarChartProps = {
    /** What the bars show, such as "Opens". */
    title: string;
    /** The oldest first, and today last. */
    days: DayValue[];
    /** "last" is for the size of something. Then the big number is the newest one and not a sum. */
    weekValue?: WeekValue;
    /** Such as "12 opens" or "1.2 GB". */
    toText: (value: number) => string;
    /** The shorter text next to a line, and in the table. */
    toShortText?: (value: number) => string;
    /** The value at the top line. */
    toTop?: (highest: number) => number;
    /** For a page with many charts. */
    isSmall?: boolean;
};

const toNumber = (value: number) => value.toLocaleString("en");

/**
 * One bar for each day. The big number is about all days, or about the bar that the user points at.
 * The arrow keys go from bar to bar.
 */
export function BarChart({
    title,
    days,
    weekValue = "sum",
    toText,
    toShortText = toNumber,
    toTop = toChartTop,
    isSmall = false,
}: BarChartProps) {
    const [chosen, setChosen] = useState<number | null>(null);

    const bars = toBars(days, weekValue);
    const last = bars.length - 1;
    const areWeeks = bars.length < days.length;

    const top = toTop(Math.max(...bars.map(({ value }) => value ?? 0)));
    const chosenBar = chosen === null ? null : bars[chosen];

    const wholeTime = weekValue === "last" ? "today" : describeTime(days, bars);

    const describe = (value: number | null) =>
        value === null ? "Not known" : toText(value);

    function chooseUnderPointer(event: PointerEvent<HTMLElement>) {
        const { left, width } = event.currentTarget.getBoundingClientRect();
        const place = Math.floor(
            ((event.clientX - left) / width) * bars.length,
        );

        setChosen(Math.min(Math.max(place, 0), last));
    }

    return (
        <div className={cn("flex flex-col", isSmall ? "gap-4" : "gap-5")}>
            <p className="flex flex-col">
                <span
                    className={cn(
                        "font-display font-bold tracking-tight tabular-nums",
                        isSmall ? "text-3xl" : "text-4xl",
                    )}
                >
                    {describe(
                        chosenBar
                            ? chosenBar.value
                            : toOneValue(days, weekValue),
                    )}
                </span>
                <span className="text-muted-foreground">
                    {chosenBar ? toBarName(chosenBar) : wholeTime}
                </span>
            </p>

            <div className="grid grid-cols-[auto_minmax(0,1fr)] gap-x-3 gap-y-2 text-sm text-muted-foreground tabular-nums">
                <div
                    aria-hidden="true"
                    className="-my-2.5 flex flex-col items-end justify-between"
                >
                    {[top, top / 2, 0].map((line) => (
                        <span key={line}>{toShortText(line)}</span>
                    ))}
                </div>

                <div
                    className={cn(
                        "relative touch-pan-y rounded-sm outline-offset-4 outline-ring has-focus-visible:outline-2",
                        isSmall ? "h-32" : "h-44",
                    )}
                    onPointerDown={chooseUnderPointer}
                    onPointerMove={chooseUnderPointer}
                    onPointerLeave={() => setChosen(null)}
                >
                    <div
                        aria-hidden="true"
                        className="absolute inset-0 flex flex-col justify-between"
                    >
                        <div className="border-t" />
                        <div className="border-t" />
                        <div className="border-t border-input" />
                    </div>

                    <div
                        aria-hidden="true"
                        className={cn(
                            "relative flex h-full",
                            bars.length > 60 ? "gap-px" : "gap-0.5",
                        )}
                    >
                        {bars.map(({ from, value }, index) => (
                            <div
                                key={from}
                                className={cn(
                                    "flex h-full flex-1 items-end justify-center",
                                    index === chosen && "bg-muted",
                                )}
                            >
                                <div
                                    className={cn(
                                        "w-full max-w-6 rounded-t bg-primary",
                                        index === chosen && "bg-foreground",
                                        value && "min-h-0.5",
                                    )}
                                    style={{
                                        height: `${((value ?? 0) / top) * 100}%`,
                                    }}
                                />
                            </div>
                        ))}
                    </div>

                    {/* Only for the keyboard and screen readers. It knows the arrow keys, Home and End. */}
                    <input
                        type="range"
                        aria-label={`${title} each ${areWeeks ? "week" : "day"}`}
                        aria-valuetext={`${toBarName(bars[chosen ?? last])}: ${describe(bars[chosen ?? last].value)}`}
                        min={0}
                        max={last}
                        value={chosen ?? last}
                        onChange={({ target }) =>
                            setChosen(Number(target.value))
                        }
                        onFocus={() => setChosen(chosen ?? last)}
                        onBlur={() => setChosen(null)}
                        className="pointer-events-none absolute inset-0 size-full opacity-0"
                    />
                </div>

                <div
                    aria-hidden="true"
                    className="col-start-2 flex justify-between"
                >
                    <span>{toShortDay(bars[0].from)}</span>
                    <span>Today</span>
                </div>
            </div>

            <MoreDetails title="Show as a table">
                <BarTable
                    bars={bars}
                    columns={[areWeeks ? "Week" : "Day", title]}
                    toText={(value) =>
                        value === null ? "Not known" : toShortText(value)
                    }
                />
            </MoreDetails>
        </div>
    );
}

/** The older days can be unknown. Then the sum is not about the whole time. */
function describeTime(days: DayValue[], bars: Bar[]) {
    const firstKnown = days.findIndex(({ value }) => value !== null);

    if (firstKnown > 0) {
        return `since ${toShortDay(days[firstKnown].date)}`;
    }

    return bars.length < days.length
        ? `in the last ${bars.length} weeks`
        : `in the last ${days.length} days`;
}

function BarTable({
    bars,
    columns: [first, second],
    toText,
}: {
    bars: Bar[];
    columns: [first: string, second: string];
    toText: (value: number | null) => string;
}) {
    return (
        <table className="w-full max-w-sm tabular-nums">
            <thead>
                <tr className="border-b text-left">
                    <th className="py-2 font-semibold">{first}</th>
                    <th className="py-2 text-right font-semibold">{second}</th>
                </tr>
            </thead>
            <tbody>
                {bars.toReversed().map((bar) => (
                    <tr key={bar.from} className="border-b last:border-0">
                        <td className="py-2">{toBarName(bar)}</td>
                        <td className="py-2 text-right">{toText(bar.value)}</td>
                    </tr>
                ))}
            </tbody>
        </table>
    );
}
