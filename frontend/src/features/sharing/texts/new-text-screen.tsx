"use client";

import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { PageHeading } from "@/components/page-heading";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { useAccount } from "@/features/account/session/login-watcher";
import { ReadyLink } from "../owner/ready-link";
import { CreateTextForm } from "./create-text-form";
import type { SharedText } from "./queries";

/** Shares a text, and then shows its link in the same place. */
export function NewTextScreen() {
    const username = useAccount().username ?? undefined;
    const [created, setCreated] = useState<SharedText | null>(null);
    const [madeOne, setMadeOne] = useState(false);

    return (
        <>
            <BackLink href="/texts">Texts</BackLink>
            <PageHeading>New text</PageHeading>

            <div className="mt-6 max-w-3xl rounded-xl border bg-card p-5 sm:p-6">
                {created ? (
                    <ReadyLink
                        title="Your text is ready"
                        url={created.url}
                        text="Everyone with this link can read your text. You can change the text later, and the link stays the same."
                    >
                        <ButtonLink
                            variant="outline"
                            href={`/texts/${created.id}`}
                        >
                            Change text
                        </ButtonLink>
                        <Button
                            variant="outline"
                            onClick={() => setCreated(null)}
                        >
                            Create another
                        </Button>
                    </ReadyLink>
                ) : (
                    <CreateTextForm
                        username={username}
                        // The button "Create another" is gone, so the focus needs a new place.
                        autoFocus={madeOne}
                        onCreated={(text) => {
                            setCreated(text);
                            setMadeOne(true);
                        }}
                    />
                )}
            </div>
        </>
    );
}
