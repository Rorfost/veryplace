"use client";

import { useRef } from "react";
import Link from "next/link";
import { ArrowLeftIcon } from "lucide-react";
import { PageHeading } from "@/components/page-heading";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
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
            <Link
                href="/settings"
                className="mb-2 flex min-h-11 w-fit items-center gap-2 rounded-sm font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
            >
                <ArrowLeftIcon aria-hidden="true" className="size-5" />
                Settings
            </Link>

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
    const lastLine = useRef<HTMLParagraphElement>(null);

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

    async function showOlder() {
        const { hasNextPage } = await events.fetchNextPage();

        // The button is gone, so the focus needs a new place.
        if (!hasNextPage) {
            lastLine.current?.focus();
        }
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

            <div className="flex flex-col items-start gap-5 md:ml-52">
                <p role="status" className="sr-only">
                    {items.length === 1
                        ? "1 entry is shown"
                        : `${items.length} entries are shown`}
                </p>

                {events.isFetchNextPageError ? (
                    <LoadingProblem
                        title="We could not load the older entries"
                        message={events.error.message}
                        loading={events.isFetchingNextPage}
                        onTryAgain={showOlder}
                    />
                ) : (
                    events.hasNextPage && (
                        <Button
                            variant="outline"
                            loading={events.isFetchingNextPage}
                            onClick={showOlder}
                        >
                            Show older
                        </Button>
                    )
                )}

                <p
                    ref={lastLine}
                    tabIndex={-1}
                    className="max-w-prose rounded-sm text-pretty text-muted-foreground outline-offset-4 outline-ring focus-visible:outline-2"
                >
                    {!events.hasNextPage && "That is everything. "}
                    We delete each entry after 90 days.
                </p>
            </div>
        </div>
    );
}

type LoadingProblemProps = {
    title: string;
    message: string;
    loading: boolean;
    onTryAgain: () => void;
};

function LoadingProblem({
    title,
    message,
    loading,
    onTryAgain,
}: LoadingProblemProps) {
    return (
        <div className="flex max-w-md flex-col items-start gap-5">
            <Alert variant="error">
                <AlertTitle>{title}</AlertTitle>
                <AlertDescription>{message}</AlertDescription>
            </Alert>

            <Button variant="outline" loading={loading} onClick={onTryAgain}>
                Try again
            </Button>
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
