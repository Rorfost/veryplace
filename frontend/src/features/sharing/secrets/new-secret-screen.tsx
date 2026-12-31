"use client";

import { BackLink } from "@/components/back-link";
import { PageHeading } from "@/components/page-heading";
import { NewSecret } from "./new-secret";

/** The page for a new secret. */
export function NewSecretScreen() {
    return (
        <>
            <BackLink href="/secrets">Secrets</BackLink>
            <PageHeading>New secret</PageHeading>

            <div className="mt-6 max-w-3xl rounded-xl border bg-card p-5 sm:p-6">
                <NewSecret />
            </div>
        </>
    );
}
