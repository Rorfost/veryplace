"use client";

import Link from "next/link";
import { BackLink } from "@/components/back-link";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { PageHeading } from "@/components/page-heading";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toDayName } from "@/lib/day-name";
import { textLink } from "../form-parts";
import { type SecurityEvent, useSecurityEvents } from "../queries";
import { useAccount } from "../session/login-watcher";
import { SecurityEventRow } from "./security-event-row";

/** Lets the user see if someone else was in the account. */
export function SecurityActivityScreen() {
    return (
        <>
            <BackLink href="/settings">Settings</BackLink>

            <PageHeading>Security activity</PageHeading>

            <div className="mt-4 mb-10 flex max-w-prose flex-col gap-3 text-pretty md:mb-14">
                <p className="text-lg text-muted-foreground">
                    Your logins and the changes to your account in the last 90
                    days.
                </p>
                <NotYou />
            </div>

            <Activity />
        </>
    );
}

function NotYou() {
    const { hasPassword } = useAccount();

    const devices = (
        <Link href="/settings#devices" className={textLink}>
            your devices
        </Link>
    );

    return (
        <p>
            <strong className="font-semibold">
                Is something here not from you?
            </strong>{" "}
            {hasPassword ? (
                <>
                    <Link href="/settings#password" className={textLink}>
                        Change your password
                    </Link>{" "}
                    now. This also logs out all other devices. Then look at{" "}
                    {devices}.
                </>
            ) : (
                <>
                    Look at {devices} and log out all the others. Then check who
                    can open your Google account.
                </>
            )}
        </p>
    );
}

function Activity() {
    const events = useSecurityEvents();

    if (events.isPending) {
        return <LoadingIndicator>Loading your activity…</LoadingIndicator>;
    }

    if (events.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load your activity"
                message={events.error.message}
                loading={events.isFetching}
                onTryAgain={() => events.refetch()}
            />
        );
    }

    const items = events.data.pages.flatMap((page) => page.items);

    if (items.length === 0) {
        return (
            <p className="max-w-prose text-pretty">
                There is nothing here yet. You will see your next login here.
            </p>
        );
    }

    return (
        <div className="flex max-w-3xl flex-col gap-10">
            {groupByDay(items, events.dataUpdatedAt).map((day) => (
                <section
                    key={day.name}
                    aria-label={day.name}
                    className="grid gap-x-8 gap-y-4 md:grid-cols-[11rem_1fr]"
                >
                    <h2 className="font-display text-xl font-bold tracking-tight md:sticky md:top-8 md:mt-4 md:self-start">
                        {day.name}
                    </h2>

                    <ul>
                        {day.events.map((event) => (
                            <SecurityEventRow
                                key={event.id}
                                event={event}
                                now={events.dataUpdatedAt}
                            />
                        ))}
                    </ul>
                </section>
            ))}

            <ListEnd
                query={events}
                shown={
                    items.length === 1
                        ? "1 entry is shown"
                        : `${items.length} entries are shown`
                }
                problem="We could not load the older entries"
                className="md:ml-52"
            >
                {!events.hasNextPage && "That is everything. "}
                We delete each entry after 90 days.
            </ListEnd>
        </div>
    );
}

/** The entries are in the order of time, so all of one day are next to each other. */
function groupByDay(events: SecurityEvent[], now: number) {
    const days: { name: string; events: SecurityEvent[] }[] = [];

    for (const event of events) {
        const name = toDayName(event.createdAt, now);
        const lastDay = days.at(-1);

        if (lastDay?.name === name) {
            lastDay.events.push(event);
        } else {
            days.push({ name, events: [event] });
        }
    }

    return days;
}
