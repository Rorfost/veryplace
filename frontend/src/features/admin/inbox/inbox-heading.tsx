import { TabsHeading } from "@/components/tabs-heading";

const tabs = [
    { address: "/admin/reports", name: "Reported links" },
    { address: "/admin/reports/feedback", name: "Feedback" },
];

/** Above both lists of what people sent us. */
export function InboxHeading() {
    return (
        <TabsHeading title="Reports" label="What people sent us" tabs={tabs} />
    );
}
