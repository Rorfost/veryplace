"use client";

import { useId, useState } from "react";
import { cn } from "cn";
import { BarChart } from "@/components/bar-chart";
import { LoadingProblem } from "@/components/loading-problem";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toSizeTop } from "@/lib/bars";
import { countOf } from "@/lib/count-of";
import { fileSize } from "@/lib/file-size";
import { OverviewHeading } from "../overview/overview-heading";
import { type DayNumbers, useDailyNumbers } from "./queries";
import { SuccessFigures } from "./success-figures";

const periods = [
    { value: "30", label: "30 days" },
    { value: "90", label: "90 days" },
    // Exactly 52 weeks, so the first bar is a whole week too.
    { value: "364", label: "1 year" },
] as const;

type Period = (typeof periods)[number]["value"];

type Chart = {
    title: string;
    help: string;
    valueOf: (day: DayNumbers) => number | null;
} & Pick<
    React.ComponentProps<typeof BarChart>,
    "toText" | "toShortText" | "toTop" | "weekValue"
>;

const inBytes = { toText: fileSize, toShortText: fileSize, toTop: toSizeTop };

const charts: Chart[] = [
    {
        title: "New users",
        help: "People who confirmed a new account.",
        valueOf: ({ newUsers }) => newUsers,
        toText: (users) => countOf(users, "user"),
    },
    {
        title: "New shared things",
        help: "Also from people without an account.",
        valueOf: ({ newItems }) => newItems,
        toText: (items) => countOf(items, "thing"),
    },
    {
        title: "Opens",
        help: "How often people opened something.",
        valueOf: ({ opens }) => opens,
        toText: (opens) => countOf(opens, "open"),
    },
    {
        title: "Traffic",
        help: "Uploads and downloads of files.",
        valueOf: ({ trafficBytes }) => trafficBytes,
        ...inBytes,
    },
    {
        title: "Files and photos",
        help: "Their space at the end of each day.",
        valueOf: ({ storageBytes }) => storageBytes,
        weekValue: "last",
        ...inBytes,
    },
    {
        title: "Database",
        help: "Its size at the end of each day.",
        valueOf: ({ databaseBytes }) => databaseBytes,
        weekValue: "last",
        ...inBytes,
    },
];

/** How the numbers of the whole app change. */
export function NumbersScreen() {
    const [period, setPeriod] = useState<Period>("30");
    const { data, error, isFetching, isPlaceholderData, refetch } =
        useDailyNumbers(period);

    return (
        <>
            <OverviewHeading />

            <div className="flex max-w-5xl flex-col gap-8">
                <ChoiceGroup
                    aria-label="Which days"
                    options={periods}
                    value={period}
                    onValueChange={setPeriod}
                />

                {data ? (
                    <div
                        aria-busy={isPlaceholderData}
                        className={cn(
                            "flex flex-col gap-10 transition-opacity duration-150 motion-reduce:transition-none",
                            isPlaceholderData && "opacity-60",
                        )}
                    >
                        <SuccessFigures numbers={data} />

                        <div className="flex flex-col gap-6">
                            <p className="max-w-prose text-pretty text-muted-foreground">
                                Point at a bar to see its day. A day starts at
                                midnight in UTC, and today still grows.
                            </p>
                            <div className="grid gap-x-14 gap-y-12 @3xl:grid-cols-2">
                                {charts.map((chart) => (
                                    <ChartSection
                                        // A bar that somebody points at does not exist in another period.
                                        key={`${chart.title} ${data.days.length}`}
                                        chart={chart}
                                        days={data.days}
                                    />
                                ))}
                            </div>
                        </div>
                    </div>
                ) : error ? (
                    <LoadingProblem
                        title="We could not load the numbers"
                        message={error.message}
                        loading={isFetching}
                        onTryAgain={() => refetch()}
                    />
                ) : (
                    <LoadingIndicator>Loading the numbers…</LoadingIndicator>
                )}
            </div>
        </>
    );
}

function ChartSection({
    chart: { title, help, valueOf, ...texts },
    days,
}: {
    chart: Chart;
    days: DayNumbers[];
}) {
    const headingId = useId();

    return (
        <section
            aria-labelledby={headingId}
            className="flex min-w-0 flex-col gap-4 border-t pt-6"
        >
            <div>
                <h2
                    id={headingId}
                    className="font-display text-xl font-bold tracking-tight"
                >
                    {title}
                </h2>
                <p className="text-muted-foreground">{help}</p>
            </div>

            <BarChart
                title={title}
                days={days.map((day) => ({
                    date: day.day,
                    value: valueOf(day),
                }))}
                isSmall
                {...texts}
            />
        </section>
    );
}
