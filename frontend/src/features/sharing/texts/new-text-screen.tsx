"use client";

import { useState } from "react";
import { PageHeading } from "@/components/page-heading";
import { Button } from "@/components/ui/button";
import { showProblem } from "@/components/show-problem";
import { useAccount } from "@/features/account/session/login-watcher";
import {
    BackToList,
    useCollectionInAddress,
} from "@/features/collections/back-to-collection";
import { useAddThings } from "@/features/collections/mutations";
import { ReadyLink } from "../owner/ready-link";
import { CreateTextForm } from "./create-text-form";
import type { SharedText } from "./queries";
import { TextQrCode } from "./text-qr-code";

/** Shares a text, and then shows its link in the same place. */
export function NewTextScreen() {
    const username = useAccount().username ?? undefined;
    const [created, setCreated] = useState<SharedText | null>(null);
    const [madeOne, setMadeOne] = useState(false);
    const collection = useCollectionInAddress();
    const addToCollection = useAddThings();

    function showCreated(text: SharedText) {
        setCreated(text);
        setMadeOne(true);

        if (collection) {
            addToCollection.mutate(
                {
                    collectionId: collection.id,
                    things: [{ kind: "TEXT", id: text.id }],
                },
                { onError: showProblem },
            );
        }
    }

    return (
        <>
            <BackToList href="/texts">Texts</BackToList>
            <PageHeading>New text</PageHeading>

            <div className="mt-6 max-w-3xl rounded-xl border bg-card p-5 sm:p-6">
                {created ? (
                    <ReadyLink
                        title="Your text is ready"
                        url={created.url}
                        text="Everyone with this link can read your text. You can change the text later, and the link stays the same."
                    >
                        <TextQrCode text={created} />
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
                        onCreated={showCreated}
                    />
                )}
            </div>
        </>
    );
}
