"use client";

import { useRef } from "react";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { PageHeading } from "@/components/page-heading";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import { countOf } from "@/lib/count-of";
import { NoItemsYet } from "../owner/no-items-yet";
import { useSecrets } from "./queries";
import { SecretRow } from "./secret-row";

/** Every secret of the user, and if somebody opened it. */
export function SecretsScreen() {
    const secrets = useSecrets();
    const items = secrets.data?.pages.flatMap((page) => page.items) ?? [];
    const content = useRef<HTMLDivElement>(null);

    return (
        <>
            <div className="flex max-w-3xl flex-wrap items-center justify-between gap-4">
                <PageHeading>Secrets</PageHeading>
                {items.length > 0 && <NewSecretButton />}
            </div>

            <div
                ref={content}
                role="region"
                aria-label="Your secrets"
                tabIndex={-1}
                className="mt-6 max-w-3xl rounded-sm outline-offset-4 outline-ring focus-visible:outline-2"
            >
                {secrets.isPending ? (
                    <LoadingIndicator>Loading your secrets…</LoadingIndicator>
                ) : secrets.isLoadingError ? (
                    <LoadingProblem
                        title="We could not load your secrets"
                        message={secrets.error.message}
                        loading={secrets.isFetching}
                        onTryAgain={() => secrets.refetch()}
                    />
                ) : items.length === 0 ? (
                    <NoItemsYet
                        text="Send a password or a code with a link that opens only one time. Here you will see if somebody opened it."
                        action={<NewSecretButton />}
                    />
                ) : (
                    <>
                        <ul>
                            {items.map((secret) => (
                                <SecretRow
                                    key={secret.id}
                                    secret={secret}
                                    now={secrets.dataUpdatedAt}
                                    // The button that was pressed is gone, so the focus needs a new place.
                                    onDeleted={() => content.current?.focus()}
                                />
                            ))}
                        </ul>

                        <ListEnd
                            className="mt-4"
                            query={secrets}
                            shown={`${countOf(items.length, "secret")} shown`}
                            problem="We could not load the older secrets"
                        >
                            {!secrets.hasNextPage &&
                                secrets.data?.pages.length !== 1 &&
                                "That is everything."}
                        </ListEnd>
                    </>
                )}
            </div>
        </>
    );
}

function NewSecretButton() {
    return <ButtonLink href="/secrets/new">New secret</ButtonLink>;
}
