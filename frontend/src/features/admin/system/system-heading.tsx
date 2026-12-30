import { cn } from "cn";
import { TabsHeading } from "@/components/tabs-heading";

const tabs = [
    { address: "/admin/system", name: "Background jobs" },
    { address: "/admin/system/database", name: "Database" },
];

/** The first section needs no line of its own, because the tabs already have one above it. */
export const systemSections = cn(
    "flex flex-col gap-10",
    "[&>section:first-child]:border-t-0 [&>section:first-child]:pt-2",
);

/** Above everything that works without the users. */
export function SystemHeading() {
    return (
        <TabsHeading
            title="System"
            label="Background jobs and database"
            tabs={tabs}
        />
    );
}
