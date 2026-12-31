import { TabsHeading } from "@/components/tabs-heading";

const tabs = [
    { address: "/admin/users", name: "All users" },
    { address: "/admin/users/banned", name: "Banned names" },
    { address: "/admin/users/history", name: "History" },
];

/** Above the list of all users, the names that nobody can choose, and what the admin did. */
export function UsersHeading() {
    return (
        <TabsHeading
            title="Users"
            label="Users, banned names and history"
            tabs={tabs}
        />
    );
}
