"use client";

import { PageHeading } from "@/components/page-heading";
import { useAccount } from "@/features/account/session/login-watcher";
import { NewLink } from "./new-link";

/** Makes short links, and finds them again. */
export function LinksScreen() {
    const { username } = useAccount();

    return (
        <>
            <PageHeading>Links</PageHeading>

            <div className="mt-6 max-w-3xl rounded-xl border bg-card p-5 sm:p-6">
                <NewLink username={username ?? undefined} />
            </div>
        </>
    );
}
