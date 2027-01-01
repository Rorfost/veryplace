"use client";

import { useState } from "react";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { InboxList } from "../inbox/inbox-list";
import { UsersHeading } from "../users/users-heading";
import { ActionRow } from "./action-row";
import { type ActionGroup, useHistory } from "./queries";

const groups = [
    { value: "CHANGES", label: "Changes" },
    { value: "VIEWS", label: "Opened pages" },
] as const;

const emptyTexts: Record<ActionGroup, string> = {
    CHANGES: "You did not change anything yet. Every change will stand here.",
    VIEWS: "When you open the page of a user, it will stand here.",
};

/** Everything that the admin did. */
export function HistoryScreen() {
    const [group, setGroup] = useState<ActionGroup>("CHANGES");
    const history = useHistory(group);

    return (
        <>
            <UsersHeading />

            <section
                aria-label="History"
                className="flex max-w-5xl flex-col gap-4"
            >
                <ChoiceGroup
                    look="quiet"
                    aria-label="Which entries"
                    options={groups}
                    value={group}
                    onValueChange={setGroup}
                />

                <p className="max-w-prose text-pretty text-muted-foreground">
                    Who did what, when and why. An entry stays for one year, and
                    nobody can change it.
                </p>

                <InboxList
                    query={history}
                    thing="action"
                    emptyText={emptyTexts[group]}
                >
                    {(action, now) => (
                        <ActionRow key={action.id} action={action} now={now} />
                    )}
                </InboxList>
            </section>
        </>
    );
}
