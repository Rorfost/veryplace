"use client";

import { InboxPage } from "../inbox/inbox-page";
import { ActionSection } from "./action-section";
import { DeviceSection } from "./device-section";
import { ActivitySection, ReportSection, TeamSection } from "./list-sections";
import { NumberSection } from "./number-section";
import { useUser } from "./queries";
import { UserFacts } from "./user-facts";

/** One user: the account, how they use the app, and what the admin can do. */
export function UserScreen({ userId }: { userId: string }) {
    return (
        <InboxPage
            query={useUser(userId)}
            thing="user"
            list={{ address: "/admin/users", name: "All users" }}
            goneText="The account was removed for good, or the address is wrong."
        >
            {(details, now) => (
                <div className="flex flex-col gap-10">
                    <UserFacts account={details.account} now={now} />
                    <ActionSection details={details} />
                    <NumberSection details={details} />
                    <DeviceSection details={details} now={now} />
                    <ReportSection userId={userId} />
                    <ActivitySection userId={userId} />
                    <TeamSection userId={userId} />
                </div>
            )}
        </InboxPage>
    );
}
