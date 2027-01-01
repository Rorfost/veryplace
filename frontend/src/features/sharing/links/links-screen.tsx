"use client";

import { FreshVisit } from "@/components/fresh-visit";
import { PageHeading } from "@/components/page-heading";
import { useAccount } from "@/features/account/session/login-watcher";
import { KeepGuestItems } from "../guests/keep-guest-items";
import { LinkList } from "./link-list";
import { NewLink } from "./new-link";

/** Makes short links, and finds them again. */
export function LinksScreen() {
    const username = useAccount().username ?? undefined;

    return (
        <>
            <PageHeading>Links</PageHeading>

            <KeepGuestItems className="mt-6" />

            <div className="mt-6 max-w-4xl rounded-xl border bg-card p-5 sm:p-6">
                {/* The form can have a password. The search below stays when the user comes back. */}
                <FreshVisit>
                    <NewLink username={username} />
                </FreshVisit>
            </div>

            <section aria-label="Your links" className="mt-10 max-w-4xl">
                <LinkList />
            </section>
        </>
    );
}
