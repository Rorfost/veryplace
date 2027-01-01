"use client";

import { LoadingProblem } from "@/components/loading-problem";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useAccount } from "@/features/account/session/login-watcher";
import { SaveWantedCopy } from "@/features/saving/save-wanted-copy";
import { KeepGuestItems } from "@/features/sharing/guests/keep-guest-items";
import { GoBackToTap } from "@/features/wanted-tap/go-back-to-tap";
import { DashboardBox } from "./dashboard-box";
import { DashboardLists } from "./dashboard-lists";
import { FirstCollection } from "./first-collection";
import { useDashboard } from "./queries";

/** The first page after the login: what to do next, and the newest things of the user. */
export function DashboardScreen() {
    const firstName = useAccount().name.split(" ")[0];
    const dashboard = useDashboard();

    return (
        <>
            <h1 className="font-display text-3xl font-bold tracking-tight wrap-anywhere md:text-4xl">
                {`Hello, ${firstName}`}
            </h1>

            <GoBackToTap />
            <SaveWantedCopy className="mt-6" />

            {dashboard.data && (
                <FirstCollection dashboard={dashboard.data} className="mt-6" />
            )}

            <div className="mt-6 max-w-5xl">
                <DashboardBox />
            </div>
            <KeepGuestItems className="mt-8" />

            <div className="mt-10">
                {dashboard.data ? (
                    <DashboardLists
                        dashboard={dashboard.data}
                        now={dashboard.dataUpdatedAt}
                    />
                ) : dashboard.isError ? (
                    <LoadingProblem
                        title="We could not load your things"
                        message={dashboard.error.message}
                        loading={dashboard.isFetching}
                        onTryAgain={() => dashboard.refetch()}
                    />
                ) : (
                    <LoadingIndicator>Loading your things…</LoadingIndicator>
                )}
            </div>
        </>
    );
}
