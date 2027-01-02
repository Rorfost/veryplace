"use client";

import { useEffect, useEffectEvent, useId, useRef, useState } from "react";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { LoadingIndicator } from "@/components/ui/spinner";
import type { ApiError } from "@/lib/api-client";
import { ABOUT_THE_COPY, LeftOut, OpenCopy } from "./saved-copy-parts";
import { useSaveCopy } from "./use-save-copy";
import {
    forgetWantedCopy,
    useWantedCopy,
    type WantedCopy,
} from "./wanted-copy";

/** After the login: saves what the user wanted to save without an account, and shows it. */
export function SaveWantedCopy({ className }: { className?: string }) {
    const wanted = useWantedCopy();
    // It stays on the page after the browser forgets it.
    const [shown, setShown] = useState(wanted);

    if (wanted && wanted !== shown) {
        setShown(wanted);
    }

    return (
        shown && (
            <Copy
                key={shown.wantedAt}
                wanted={shown}
                onClose={() => {
                    forgetWantedCopy();
                    setShown(null);
                }}
                className={className}
            />
        )
    );
}

type CopyProps = {
    wanted: WantedCopy;
    onClose: () => void;
    className?: string;
};

function Copy({ wanted, onClose, className }: CopyProps) {
    const { visitKey, inside, name, page } = wanted;
    const save = useSaveCopy();
    const hasStarted = useRef(false);
    const titleId = useId();

    const saveNow = () =>
        save.mutate(
            { visitKey, inside },
            {
                onSuccess: forgetWantedCopy,
                onError: (error) => {
                    if (!canWorkLater(error)) {
                        forgetWantedCopy();
                    }
                },
            },
        );

    const start = useEffectEvent(() => {
        // While we develop, React runs every effect two times, but one copy is enough.
        if (!hasStarted.current) {
            hasStarted.current = true;
            saveNow();
        }
    });

    useEffect(() => start(), []);

    if (!save.data && !save.error) {
        return (
            <div className={className}>
                <LoadingIndicator>Saving “{name}”…</LoadingIndicator>
            </div>
        );
    }

    const hasEnded = save.error?.code === "VISIT_ENDED";

    return (
        <section aria-labelledby={titleId} className={className}>
            <div className="flex max-w-5xl flex-col gap-4 rounded-xl border bg-card p-5 motion-safe:animate-appear sm:p-6">
                <h2
                    id={titleId}
                    className="font-display text-xl font-bold tracking-tight wrap-anywhere"
                >
                    {save.data ? "Saved: " : "Not saved yet: "}
                    {name}
                </h2>

                {save.data && (
                    <>
                        <p className="-mt-2 max-w-prose text-pretty text-muted-foreground">
                            {ABOUT_THE_COPY}
                        </p>
                        <LeftOut leftOut={save.data.leftOut} />
                    </>
                )}

                {hasEnded && (
                    <p className="-mt-2 max-w-prose text-pretty text-muted-foreground">
                        You opened it some time ago. Open the link once more and
                        choose “Save to my VeryPlace” there.
                    </p>
                )}

                {save.error && !hasEnded && (
                    <Alert variant="error">{save.error.message}</Alert>
                )}

                <div className="flex flex-wrap gap-3">
                    {save.data && <OpenCopy copy={save.data} />}
                    {hasEnded && (
                        <ButtonLink href={page} prefetch={false}>
                            Open the link
                        </ButtonLink>
                    )}
                    {save.error && canWorkLater(save.error) && (
                        <Button loading={save.isPending} onClick={saveNow}>
                            Try again
                        </Button>
                    )}
                    <Button variant="ghost" onClick={onClose}>
                        Close
                    </Button>
                </div>
            </div>
        </section>
    );
}

/** No connection, a problem on our side, or too many copies in this hour. */
const canWorkLater = ({ status }: ApiError) =>
    status === 0 || status === 429 || status >= 500;
