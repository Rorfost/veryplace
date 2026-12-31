import { useState } from "react";
import { GiftIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { CopyButton } from "@/components/ui/copy-button";
import {
    Field,
    FieldDescription,
    FieldError,
    FieldLabel,
} from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import {
    isTurnedOn,
    type ShareActions,
    type ShareInBox,
} from "@/features/sharing/box/share";
import { BoxPart } from "@/features/sharing/box/share-box";
import type { ApiError } from "@/lib/api-client";
import { toLocalInput } from "@/lib/local-input";
import { toDateAndTime } from "@/lib/long-date";
import { withoutScheme } from "@/lib/short-address";
import { rulesOf } from "./collect-part";
import { useChangeCollecting, useCollecting } from "./queries";

type SurprisePartProps = {
    collectionId: string;
    /** The normal link. In a surprise, it is the one for the person who gets it. */
    share: ShareInBox | null;
    actions: ShareActions;
};

/** Many people add something, and one person sees all of it on a day. */
export function SurprisePart({
    collectionId,
    share,
    actions,
}: SurprisePartProps) {
    const collecting = useCollecting(collectionId).data;
    const addLink = collecting?.link?.share;

    if (!collecting || share?.status === "BLOCKED") {
        return null;
    }

    const isPlanned =
        share?.status === "NOT_OPEN_YET" && addLink && isTurnedOn(addLink);

    return (
        <BoxPart title="Surprise">
            {isPlanned ? (
                <TwoLinks addLink={addLink} surprise={share} />
            ) : (
                <PlanForm
                    collectionId={collectionId}
                    share={share}
                    actions={actions}
                />
            )}
        </BoxPart>
    );
}

/** The two names say who gets which link, because a mix-up would spoil everything. */
function TwoLinks({
    addLink,
    surprise,
}: {
    addLink: ShareInBox;
    surprise: ShareInBox;
}) {
    return (
        <div className="flex flex-col gap-5">
            <SurpriseLink
                title="1. For everybody who adds something"
                text="It works now. Everything waits until you keep it."
                url={addLink.url}
                copyLabel="Copy link for the helpers"
            />
            <SurpriseLink
                title="2. For the person who gets the surprise"
                text={`It opens on ${toDateAndTime(surprise.opensAt ?? "")}. Before that, it says only that something is waiting.`}
                url={surprise.url}
                copyLabel="Copy link of the surprise"
            />
            <p className="text-sm text-pretty text-muted-foreground">
                We remind you two days before, so you can still keep what is
                waiting. To change the day, open the options of the link above.
            </p>
        </div>
    );
}

type SurpriseLinkProps = {
    title: string;
    text: string;
    url: string;
    copyLabel: string;
};

function SurpriseLink({ title, text, url, copyLabel }: SurpriseLinkProps) {
    return (
        <div className="flex flex-col items-start gap-2 rounded-xl border bg-card p-4">
            <p className="font-semibold">{title}</p>
            <p className="text-sm text-pretty text-muted-foreground">{text}</p>
            <p className="font-medium wrap-anywhere">{withoutScheme(url)}</p>
            <CopyButton text={url} label={copyLabel} className="mt-1" />
        </div>
    );
}

function PlanForm({ collectionId, share, actions }: SurprisePartProps) {
    const collecting = useCollecting(collectionId).data;
    const { start } = useChangeCollecting(collectionId);
    const [isOpen, setIsOpen] = useState(false);
    const [now] = useState(Date.now);
    const [day, setDay] = useState("");
    const [problem, setProblem] = useState<string>();
    const [isSaving, setIsSaving] = useState(false);

    async function plan(event: React.FormEvent) {
        event.preventDefault();

        if (day === "") {
            setProblem("Choose a day and a time.");
            return;
        }

        const opensAt = new Date(day).toISOString();
        setProblem(undefined);
        setIsSaving(true);

        try {
            // The day comes first, so the surprise is never open for a moment.
            await (share
                ? actions.change({ opensAt, turnedOff: false })
                : actions.create?.({ opensAt }));

            if (collecting) {
                await start.mutateAsync(rulesOf(collecting));
            }
        } catch (error) {
            setProblem((error as ApiError).message);
        } finally {
            setIsSaving(false);
        }
    }

    if (!isOpen) {
        return (
            <div className="flex flex-col items-start gap-4">
                <p className="text-pretty text-muted-foreground">
                    For a birthday or a goodbye: many people add photos and
                    words with one link, and one person opens everything on a
                    day that you choose.
                </p>
                <Button variant="outline" onClick={() => setIsOpen(true)}>
                    <GiftIcon aria-hidden="true" />
                    Plan a surprise
                </Button>
            </div>
        );
    }

    return (
        <form
            onSubmit={plan}
            noValidate
            className="flex flex-col items-start gap-5"
        >
            <Field invalid={problem !== undefined}>
                <FieldLabel>When should it open?</FieldLabel>
                <Input
                    autoFocus
                    type="datetime-local"
                    min={toLocalInput(now)}
                    value={day}
                    onChange={(event) => setDay(event.target.value)}
                    className="max-w-xs"
                />
                <FieldError>{problem}</FieldError>
                <FieldDescription>
                    {share?.status === "ACTIVE"
                        ? "The link that you have now closes until this day, also for people who opened it before."
                        : "You get two links: one to add something, and one for the person who gets the surprise."}
                </FieldDescription>
            </Field>

            <Button type="submit" loading={isSaving}>
                Make the two links
            </Button>
        </form>
    );
}
