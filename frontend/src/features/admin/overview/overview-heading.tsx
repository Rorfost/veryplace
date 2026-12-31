import { TabsHeading } from "@/components/tabs-heading";

const tabs = [
    { address: "/admin", name: "Now" },
    { address: "/admin/numbers", name: "Over time" },
];

/** Above the numbers of today, and above how they changed. */
export function OverviewHeading() {
    return (
        <TabsHeading
            title="Overview"
            label="Numbers now and over time"
            tabs={tabs}
        />
    );
}
