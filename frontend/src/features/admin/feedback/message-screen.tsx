"use client";

import { useState } from "react";
import { MainHeading } from "@/components/main-heading";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { Field, FieldLabel } from "@/components/ui/field";
import { FormError } from "@/components/ui/form";
import { toDeviceName } from "@/features/account/device-name";
import { toDayAndTime } from "@/lib/day-name";
import { EmailLink } from "../inbox/email-link";
import { Fact, Facts } from "../inbox/facts";
import { InboxPage } from "../inbox/inbox-page";
import { type WorkStatus, workStatusChoices } from "../inbox/work-status";
import { messageKinds } from "./message-kinds";
import { useChangeStatus } from "./mutations";
import {
    type FeedbackMessage,
    type MessageDetails,
    pictureAddress,
    useMessage,
} from "./queries";

/** One message from a user, and everything that helps to understand it. */
export function MessageScreen({ feedbackId }: { feedbackId: string }) {
    return (
        <InboxPage
            query={useMessage(feedbackId)}
            thing="message"
            list={{ address: "/admin/reports/feedback", name: "Feedback" }}
        >
            {({ message, sender }, now) => (
                <div className="flex max-w-3xl flex-col gap-8">
                    <MainHeading className="text-2xl md:text-3xl">
                        {messageKinds[message.kind].name}
                    </MainHeading>

                    <p
                        dir="auto"
                        className="max-w-prose text-lg wrap-anywhere whitespace-pre-line"
                    >
                        {message.message}
                    </p>

                    <StatusField
                        feedbackId={message.id}
                        status={message.status}
                    />

                    <MessageFacts message={message} sender={sender} now={now} />

                    {message.hasScreenshot && (
                        <Picture address={pictureAddress(message.id)} />
                    )}
                </div>
            )}
        </InboxPage>
    );
}

type StatusFieldProps = { feedbackId: string; status: WorkStatus };

/** Saves at once. The new choice shows before the answer, so it feels like every other choice. */
function StatusField({ feedbackId, status }: StatusFieldProps) {
    const change = useChangeStatus(feedbackId);

    return (
        <div className="flex flex-col gap-3">
            <FormError>{change.error?.message}</FormError>

            <Field>
                <FieldLabel>Status</FieldLabel>
                <ChoiceGroup
                    options={workStatusChoices}
                    value={change.isPending ? change.variables : status}
                    onValueChange={(next) => change.mutate(next)}
                />
            </Field>
        </div>
    );
}

function MessageFacts({
    message,
    sender,
    now,
}: MessageDetails & { now: number }) {
    return (
        <Facts>
            <Fact name="Sent">{toDayAndTime(message.sentAt, now)}</Fact>
            <Fact name="From">
                {sender
                    ? (sender.username ?? "A user without a username")
                    : "A deleted account"}
            </Fact>

            {sender && (
                <Fact name="Email">
                    <EmailLink
                        email={sender.email}
                        subject="Your message to VeryPlace"
                    />
                </Fact>
            )}

            <Fact name="Page">{message.page ?? "Unknown"}</Fact>
            <Fact name="Device">{toDeviceName(message)}</Fact>

            {message.windowWidth !== null && message.windowHeight !== null && (
                <Fact name="Window">{describeWindow(message)}</Fact>
            )}
        </Facts>
    );
}

const describeWindow = ({ windowWidth, windowHeight }: FeedbackMessage) =>
    `${windowWidth} × ${windowHeight} pixels`;

function Picture({ address }: { address: string }) {
    const [isBroken, setIsBroken] = useState(false);

    if (isBroken) {
        return (
            <p role="status" className="text-muted-foreground">
                We could not load the picture. Reload the page to try again.
            </p>
        );
    }

    return (
        <a
            href={address}
            target="_blank"
            rel="noreferrer"
            className="w-fit rounded-lg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
        >
            {/* eslint-disable-next-line @next/next/no-img-element -- Only the admin may load it, and it is small already. */}
            <img
                src={address}
                alt="The picture of the user, in full size (new tab)"
                className="max-h-150 max-w-full rounded-lg border"
                onError={() => setIsBroken(true)}
            />
        </a>
    );
}
