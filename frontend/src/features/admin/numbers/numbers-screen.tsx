"use client";

import { useId, useState } from "react";
import { cn } from "cn";
import { BarChart } from "@/components/bar-chart";
import { LoadingProblem } from "@/components/loading-problem";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { LoadingIndicator } from "@/components/ui/spinner";
import { OverviewHeading } from "../overview/overview-heading";
import { type Chart, chartGroups } from "./charts";
import { DownloadNumbers } from "./download-numbers";
import { type DayNumbers, useDailyNumbers } from "./queries";
import { SuccessFigures } from "./success-figures";
import { VisitShares } from "./visit-shares";

const periods = [
    { value: "30", label: "30 days" },
    { value: "90", label: "90 days" },
    // Exactly 52 weeks, so the first bar is a whole week too.
    { value: "364", label: "1 year" },
] as const;

type Period = (typeof periods)[number]["value"];

/** How the numbers of the whole app change. */
export function NumbersScreen() {
    const [period, setPeriod] = useState<Period>("30");
    const { data, error, isFetching, isPlaceholderData, refetch } =
        useDailyNumbers(period);

    return (
        <>
            <OverviewHeading />

            <div className="flex max-w-5xl flex-col gap-8">
                <div className="flex flex-wrap justify-between gap-3">
                    <ChoiceGroup
                        look="quiet"
                        aria-label="Which days"
                        options={periods}
                        value={period}
                        onValueChange={setPeriod}
                    />
                    {data && <DownloadNumbers days={data.days} />}
                </div>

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
                        </div>

                        {chartGroups.map(({ title, charts }) => (
                            <ChartGroup
                                // A bar that somebody points at does not exist in another period.
                                key={`${title} ${data.days.length}`}
                                title={title}
                                charts={charts}
                                days={data.days}
                            />
                        ))}

                        <VisitShares visits={data.visits} />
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

function ChartGroup({
    title,
    charts,
    days,
}: {
    title: string;
    charts: Chart[];
    days: DayNumbers[];
}) {
    const headingId = useId();

    return (
        <section aria-labelledby={headingId} className="flex flex-col gap-5">
            <h2
                id={headingId}
                className="font-display text-2xl font-bold tracking-tight"
            >
                {title}
            </h2>
            <div className="grid gap-x-14 gap-y-12 @3xl:grid-cols-2">
                {charts.map((chart) => (
                    <ChartSection key={chart.title} chart={chart} days={days} />
                ))}
            </div>
        </section>
    );
}

function ChartSection({
    chart: { title, help, number, ...texts },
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
                <h3
                    id={headingId}
                    className="font-display text-xl font-bold tracking-tight"
                >
                    {title}
                </h3>
                <p className="text-muted-foreground">{help}</p>
            </div>

            <BarChart
                title={title}
                days={days.map((day) => ({
                    date: day.day,
                    value: day[number],
                }))}
                isSmall
                {...texts}
            />
        </section>
    );
}
