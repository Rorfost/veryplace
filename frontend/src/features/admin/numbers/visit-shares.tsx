import { useId } from "react";
import { Shares } from "@/features/sharing/analytics/shares";
import type { DailyNumbers } from "./queries";

type Visits = DailyNumbers["visits"];

const areaNames: Record<Visits["areas"][number]["area"], string> = {
    HOME: "Home page",
    SHARED: "Something shared",
    PROFILE: "Public profile",
    LOGIN: "Login and sign-up",
    APP: "The app, with a login",
    OTHER: "Another page",
};

const sourceNames: Record<Visits["sources"][number]["source"], string> = {
    DIRECT: "Address, bookmark or app",
    SEARCH: "Search engine",
    SOCIAL: "Social media",
    OTHER_WEBSITE: "Another website",
};

const deviceNames: Record<Visits["devices"][number]["device"], string> = {
    PHONE: "Phone",
    COMPUTER: "Computer",
};

/** Where the visitors arrived, where they came from, and what they used. Only words, never an address. */
export function VisitShares({ visits }: { visits: Visits }) {
    const headingId = useId();
    const total = visits.areas.reduce((sum, { visits }) => sum + visits, 0);

    if (total === 0) {
        return null;
    }

    return (
        <section aria-labelledby={headingId} className="border-t pt-6">
            <h2
                id={headingId}
                className="font-display text-xl font-bold tracking-tight"
            >
                The visitors
            </h2>
            <p className="text-muted-foreground">
                All visits of these days, split in three ways.
            </p>

            <div className="mt-6 grid gap-x-14 gap-y-8 @2xl:grid-cols-3">
                <Shares
                    title="First page"
                    total={total}
                    shares={visits.areas.map(({ area, visits }) => ({
                        name: areaNames[area],
                        opens: visits,
                    }))}
                />
                <Shares
                    title="Where they came from"
                    total={total}
                    shares={visits.sources.map(({ source, visits }) => ({
                        name: sourceNames[source],
                        opens: visits,
                    }))}
                />
                <Shares
                    title="Devices"
                    total={total}
                    shares={visits.devices.map(({ device, visits }) => ({
                        name: deviceNames[device],
                        opens: visits,
                    }))}
                />
            </div>
        </section>
    );
}
