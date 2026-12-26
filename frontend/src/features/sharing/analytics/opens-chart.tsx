import { type PointerEvent, useState } from "react";
import { cn } from "cn";
import { countOf } from "@/lib/count-of";
import { type Counted, countedTitles } from "../owner/item-state";
import { type Bar, toBarName, toBars, toChartTop, toShortDay } from "./bars";
import { MoreDetails } from "./more-details";
import type { Analytics } from "./queries";

type OpensChartProps = { numbers: Analytics; counted: Counted };

/**
 * How often an item was opened, as one bar for each day. The big number is about all days, or about
 * the bar that the user points at. The arrow keys go from bar to bar.
 */
export function OpensChart({ numbers, counted }: OpensChartProps) {
    const [chosen, setChosen] = useState<number | null>(null);

    const bars = toBars(numbers.days);
    const last = bars.length - 1;
    const areWeeks = bars.length < numbers.days.length;

    const top = toChartTop(Math.max(...bars.map(({ opens }) => opens)));
    const chosenBar = chosen === null ? null : bars[chosen];

    const period = areWeeks
        ? `${bars.length} weeks`
        : `${numbers.days.length} days`;

    function chooseUnderPointer(event: PointerEvent<HTMLElement>) {
        const { left, width } = event.currentTarget.getBoundingClientRect();
        const place = Math.floor(
            ((event.clientX - left) / width) * bars.length,
        );

        setChosen(Math.min(Math.max(place, 0), last));
    }

    return (
        <div className="flex flex-col gap-5">
            <p className="flex flex-col">
                <span className="font-display text-4xl font-bold tracking-tight tabular-nums">
                    {countOf(chosenBar?.opens ?? numbers.opens, counted)}
                </span>
                <span className="text-muted-foreground">
                    {chosenBar ? toBarName(chosenBar) : `in the last ${period}`}
                </span>
            </p>

            <div className="grid grid-cols-[auto_minmax(0,1fr)] gap-x-3 gap-y-2 text-sm text-muted-foreground tabular-nums">
                <div
                    aria-hidden="true"
                    className="-my-2.5 flex flex-col items-end justify-between"
                >
                    {[top, top / 2, 0].map((line) => (
                        <span key={line}>{line.toLocaleString("en")}</span>
                    ))}
                </div>

                <div
                    className="relative h-44 touch-pan-y rounded-sm outline-offset-4 outline-ring has-focus-visible:outline-2"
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
                        {bars.map((bar, index) => (
                            <div
                                key={bar.from}
                                className={cn(
                                    "flex h-full flex-1 items-end justify-center",
                                    index === chosen && "bg-muted",
                                )}
                            >
                                <div
                                    className={cn(
                                        "w-full max-w-6 rounded-t bg-primary",
                                        index === chosen && "bg-foreground",
                                        bar.opens > 0 && "min-h-0.5",
                                    )}
                                    style={{
                                        height: `${(bar.opens / top) * 100}%`,
                                    }}
                                />
                            </div>
                        ))}
                    </div>

                    {/* Only for the keyboard and screen readers. It knows the arrow keys, Home and End. */}
                    <input
                        type="range"
                        aria-label={`${countedTitles[counted]} each ${areWeeks ? "week" : "day"}`}
                        aria-valuetext={describe(bars[chosen ?? last], counted)}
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
                <OpensTable
                    bars={bars}
                    columns={[
                        areWeeks ? "Week" : "Day",
                        countedTitles[counted],
                    ]}
                />
            </MoreDetails>
        </div>
    );
}

function OpensTable({
    bars,
    columns: [first, second],
}: {
    bars: Bar[];
    columns: [first: string, second: string];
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
                        <td className="py-2 text-right">
                            {bar.opens.toLocaleString("en")}
                        </td>
                    </tr>
                ))}
            </tbody>
        </table>
    );
}

function describe(bar: Bar, counted: Counted) {
    return `${toBarName(bar)}: ${countOf(bar.opens, counted)}`;
}
