import { TabsHeading } from "@/components/tabs-heading";

const tabs = [
    { address: "/admin/users", name: "All users" },
    { address: "/admin/users/history", name: "History" },
];

/** Above the list of all users, and above what the admin did with them. */
export function UsersHeading() {
    return <TabsHeading title="Users" label="Users and history" tabs={tabs} />;
}
