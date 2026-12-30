import { TabsHeading } from "@/components/tabs-heading";

const tabs = [
    { address: "/shared", name: "With me" },
    { address: "/shared/by-me", name: "By me" },
];

export function SharedHeading() {
    return (
        <TabsHeading
            title="Shared"
            label="Shared with me and by me"
            tabs={tabs}
        />
    );
}
