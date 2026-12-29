"use client";

import { useState } from "react";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { AgreementNote } from "@/features/legal/agreement-note";
import { toLongDate } from "@/lib/long-date";
import { ReadyLink } from "../owner/ready-link";
import { GuestForm } from "./guest-form";
import { type GuestItem, useGuestItems } from "./guest-items";
import type { GuestKind } from "./schemas";

type GuestComposerProps = {
    /** The name of the field. */
    label: string;
    /** For a page that does not show the list of all things by itself. */
    linksToList?: boolean;
    /** Stands below the form as long as nothing is shared. */
    belowForm?: React.ReactNode;
    onKindChange?: (kind: GuestKind | null) => void;
};

/** Shares a link or a text without an account, and then shows the new link in the same place. */
export function GuestComposer({
    label,
    linksToList = false,
    belowForm,
    onKindChange,
}: GuestComposerProps) {
    const [shared, setShared] = useState<GuestItem | null>(null);
    const [madeOne, setMadeOne] = useState(false);
    const hasItems = Boolean(useGuestItems()?.length);

    return (
        <div>
            {shared ? (
                <SharedNow item={shared} onAgain={() => setShared(null)} />
            ) : (
                <>
                    <GuestForm
                        label={label}
                        // The button "Share something else" is gone, so the focus needs a new place.
                        autoFocus={madeOne}
                        onKindChange={onKindChange}
                        onShared={(item) => {
                            setShared(item);
                            setMadeOne(true);
                        }}
                    />
                    <AgreementNote action="When you share" className="mt-3" />
                    {belowForm}
                </>
            )}

            {linksToList && hasItems && (
                <Link
                    href="/share"
                    className="mt-1 flex min-h-11 w-fit items-center rounded-sm font-medium text-link underline decoration-1 underline-offset-4 hover:decoration-2 focus-visible:outline-2 focus-visible:outline-ring"
                >
                    See what you shared here
                </Link>
            )}
        </div>
    );
}

type SharedNowProps = {
    item: GuestItem;
    onAgain: () => void;
};

function SharedNow({ item, onAgain }: SharedNowProps) {
    const isLink = item.kind === "link";

    return (
        <div className="rounded-xl border bg-card p-5 sm:p-6">
            <ReadyLink
                title={
                    isLink ? "Your short link is ready" : "Your text is ready"
                }
                url={item.shortUrl}
                text={
                    <>
                        {isLink ? "It opens " : "It starts with "}
                        <span className="wrap-anywhere text-foreground">
                            {item.label}
                        </span>
                        {`, and works until ${toLongDate(item.expiresAt)}.`}
                    </>
                }
            >
                <Button variant="outline" onClick={onAgain}>
                    Share something else
                </Button>
            </ReadyLink>

            <div className="mt-6 flex flex-wrap items-center gap-x-6 gap-y-3 border-t pt-5">
                <div className="min-w-60 flex-1">
                    <p className="font-display text-xl font-bold tracking-tight">
                        Keep it, and make it yours
                    </p>
                    <p className="mt-1 text-pretty text-muted-foreground">
                        A free account gives it a name such as{" "}
                        <span className="font-medium whitespace-nowrap text-foreground">
                            /s/asha/goa-trip
                        </span>
                        , a password, a QR code and no end date. It also has
                        room for your notes, tasks, bookmarks and files.
                    </p>
                </div>
                <ButtonLink href="/signup" variant="secondary">
                    Keep it with an account
                </ButtonLink>
            </div>
        </div>
    );
}
