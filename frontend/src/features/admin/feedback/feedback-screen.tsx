"use client";

import { useState } from "react";
import { ItemRow } from "@/components/item-row";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { toDeviceName } from "@/features/account/device-name";
import { timeAgo } from "@/lib/time-ago";
import { InboxHeading } from "../inbox/inbox-heading";
import { InboxList } from "../inbox/inbox-list";
import { type WorkStatus, workStatusChoices } from "../inbox/work-status";
import { messageKinds } from "./message-kinds";
import {
    type FeedbackFilter,
    type FeedbackMessage,
    useFeedback,
} from "./queries";

const kindChoices = [
    { value: "ALL", label: "All" },
    { value: "PROBLEM", label: "Problems" },
    { value: "IDEA", label: "Ideas" },
    { value: "OTHER", label: "Other" },
] as const;

const emptyTexts: Record<WorkStatus, string> = {
    NEW: "No new messages. Problems and ideas of your users will stand here.",
    IN_PROGRESS: "You are not working on any message.",
    RESOLVED: "The messages that you finished will stand here.",
};

/** What users told us with the feedback form. */
export function FeedbackScreen() {
    const [status, setStatus] = useState<WorkStatus>("NEW");
    const [kind, setKind] = useState<FeedbackFilter["kind"]>("ALL");
    const messages = useFeedback({ status, kind });

    return (
        <>
            <InboxHeading />

            <section
                aria-label="Feedback"
                className="flex max-w-5xl flex-col gap-4"
            >
                <div className="flex flex-wrap gap-x-8 gap-y-3">
                    <ChoiceGroup
                        look="quiet"
                        aria-label="Which messages"
                        options={workStatusChoices}
                        value={status}
                        onValueChange={setStatus}
                    />
                    <ChoiceGroup
                        look="quiet"
                        aria-label="About what"
                        options={kindChoices}
                        value={kind}
                        onValueChange={setKind}
                    />
                </div>

                <InboxList
                    query={messages}
                    thing="message"
                    emptyText={
                        kind === "ALL"
                            ? emptyTexts[status]
                            : "No message fits these filters."
                    }
                >
                    {(message, now) => (
                        <MessageRow
                            key={message.id}
                            message={message}
                            now={now}
                        />
                    )}
                </InboxList>
            </section>
        </>
    );
}

function MessageRow({
    message,
    now,
}: {
    message: FeedbackMessage;
    now: number;
}) {
    const kind = messageKinds[message.kind];
    const device = toDeviceName(message);

    return (
        <ItemRow
            icon={kind.icon}
            href={`/admin/reports/feedback/${message.id}`}
            title={message.message}
            details={message.page ? `${message.page} with ${device}` : device}
            side={[kind.name, timeAgo(message.sentAt, now)]}
        />
    );
}
