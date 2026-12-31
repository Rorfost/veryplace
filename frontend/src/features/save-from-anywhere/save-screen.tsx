"use client";

import { useState } from "react";
import { PageHeading } from "@/components/page-heading";
import { useAccount } from "@/features/account/session/login-watcher";
import { useHasStarted } from "@/lib/use-has-started";
import { Explanation } from "./explanation";
import { findIncoming, forgetIncoming } from "./incoming-thing";
import { findLastChoice, keepLastChoice } from "./last-choice";
import { SaveWebsite } from "./save-website";
import { SaveWords } from "./save-words";

/** Saves what came from another website or app. When nothing came, it says how that works. */
export function SaveScreen() {
    // Only the browser knows what came.
    return useHasStarted() ? <Incoming /> : null;
}

function Incoming() {
    const { id: accountId } = useAccount();
    const [thing] = useState(() => findIncoming(Date.now()));
    const [collectionId, setCollectionId] = useState(() =>
        findLastChoice(accountId),
    );

    function choose(collectionId: string | undefined) {
        setCollectionId(collectionId);
        keepLastChoice(accountId, collectionId);
    }

    if (!thing?.address && !thing?.text) {
        return <Explanation />;
    }

    return (
        <div className="max-w-xl">
            <PageHeading>Save this</PageHeading>

            <div className="mt-6">
                {thing.address ? (
                    <SaveWebsite
                        thing={{ ...thing, address: thing.address }}
                        collectionId={collectionId}
                        onChooseCollection={choose}
                        onSaved={forgetIncoming}
                    />
                ) : (
                    <SaveWords
                        text={thing.text!}
                        collectionId={collectionId}
                        onChooseCollection={choose}
                    />
                )}
            </div>
        </div>
    );
}
