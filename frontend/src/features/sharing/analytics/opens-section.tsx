import { useState } from "react";
import { cn } from "cn";
import { LoadingProblem } from "@/components/loading-problem";
import { PageSection } from "@/components/page-section";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { LoadingIndicator } from "@/components/ui/spinner";
import { countOf } from "@/lib/count-of";
import { describeOpens, type SharedItem } from "../owner/item-state";
import { MoreDetails } from "./more-details";
import { OpensChart } from "./opens-chart";
import { type Analytics, type AnalyticsPath, useAnalytics } from "./queries";
import { Shares } from "./shares";

const periods = [
    { value: "7", label: "7 days" },
    { value: "30", label: "30 days" },
    { value: "90", label: "90 days" },
    // Exactly 52 weeks, so the first bar is a whole week too.
    { value: "364", label: "1 year" },
] as const;

type Period = (typeof periods)[number]["value"];

type OpensSectionProps = {
    /** Such as "link". */
    kind: string;
    item: SharedItem;
    /** Where the item is in the cache, so its numbers go away together with it. */
    itemKey: string[];
    path: AnalyticsPath;
};

/** How often, from where and with which devices people opened an item. */
export function OpensSection({ kind, item, itemKey, path }: OpensSectionProps) {
    return (
        <PageSection
            title="Opens"
            help={`How often people opened this ${kind}. We count opens, and save nothing about who the people are.`}
        >
            {item.openCount === 0 ? (
                <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                    Nobody opened this {kind} yet. When people do, you will see
                    here when they came and from where.
                </p>
            ) : (
                <Opens item={item} itemKey={itemKey} path={path} />
            )}
        </PageSection>
    );
}

function Opens({
    item,
    itemKey,
    path,
}: Pick<OpensSectionProps, "item" | "itemKey" | "path">) {
    const [period, setPeriod] = useState<Period>("30");
    const { data, error, isFetching, isPlaceholderData, refetch } =
        useAnalytics(path, itemKey, period);

    return (
        <div className="flex max-w-xl flex-col gap-6">
            <ChoiceGroup
                aria-label="Which days"
                options={periods}
                value={period}
                onValueChange={setPeriod}
                className="grid grid-cols-4 @xl:flex"
            />

            {data ? (
                <div
                    aria-busy={isPlaceholderData}
                    className={cn(
                        "flex flex-col gap-8 transition-opacity duration-150 motion-reduce:transition-none",
                        isPlaceholderData && "opacity-60",
                    )}
                >
                    {data.opens === 0 ? (
                        <p className="text-lg text-muted-foreground">
                            Nobody opened it in this time.
                        </p>
                    ) : (
                        <Numbers numbers={data} />
                    )}
                </div>
            ) : error ? (
                <LoadingProblem
                    title="We could not load the numbers"
                    message={error.message}
                    loading={isFetching}
                    onTryAgain={() => refetch()}
                />
            ) : (
                <LoadingIndicator className="h-72 items-start">
                    Loading the numbers…
                </LoadingIndicator>
            )}

            <div>
                <p className="text-muted-foreground tabular-nums">
                    {item.maxOpens === null
                        ? `${countOf(item.openCount, "open")} since the start`
                        : `${describeOpens(item)} are used`}
                </p>

                <MoreDetails title="How we count">
                    <ul className="flex max-w-prose list-disc flex-col gap-1.5 pl-5 text-muted-foreground">
                        <li>
                            Somebody who opens it three times counts as three
                            opens.
                        </li>
                        <li>The previews in chat apps do not count.</li>
                        <li>
                            Most apps do not say where a click came from. This
                            is “Unknown”.
                        </li>
                        <li>An iPad often says that it is a computer.</li>
                    </ul>
                </MoreDetails>
            </div>
        </div>
    );
}

function Numbers({ numbers }: { numbers: Analytics }) {
    return (
        <>
            <OpensChart key={numbers.days.length} numbers={numbers} />

            <div className="flex flex-col gap-8 @xl:flex-row @xl:gap-10">
                <Shares
                    title="Where they came from"
                    shares={toWebsiteShares(numbers)}
                    total={numbers.opens}
                />
                <Shares
                    title="Devices"
                    shares={numbers.devices.map(({ device, opens }) => ({
                        name: deviceNames[device],
                        opens,
                    }))}
                    total={numbers.opens}
                />
            </div>
        </>
    );
}

const deviceNames = {
    PHONE: "Phone",
    TABLET: "Tablet",
    COMPUTER: "Computer",
    UNKNOWN: "Unknown",
};

/** The backend sends only the websites with the most opens. "Others" is the rest. */
function toWebsiteShares({ websites, opens }: Analytics) {
    const shares = websites.map((website) => ({
        name: website.website ?? "Unknown",
        opens: website.opens,
    }));
    const others =
        opens - shares.reduce((sum, website) => sum + website.opens, 0);

    return others > 0 ? [...shares, { name: "Others", opens: others }] : shares;
}
