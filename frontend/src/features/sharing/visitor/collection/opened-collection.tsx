import { useEffect, useState } from "react";
import { MainHeading } from "@/components/main-heading";
import { Alert } from "@/components/ui/alert";
import { ButtonLink } from "@/components/ui/button-link";
import { EditButton } from "@/features/access/join/edit-button";
import { type Row, toRows } from "@/features/collections/open-collection/rows";
import { SectionHeading } from "@/features/collections/open-collection/section-heading";
import { StepMark } from "@/features/collections/steps/step-mark";
import { StepProgress } from "@/features/collections/steps/step-progress";
import { SaveButton } from "@/features/saving/save-button";
import { VoteList } from "@/features/votes/vote-list";
import { useWantedTap } from "@/features/wanted-tap/use-wanted-tap";
import { useWork } from "@/features/work/queries";
import { WorkSummary } from "@/features/work/work-summary";
import { momentIn } from "@/lib/calendar-day";
import { toLongDate } from "@/lib/long-date";
import type { SharedLink } from "../../shared-link";
import { WrittenBySomeone } from "../opened-sheet";
import type { SharedCollection, SharedThing } from "./queries";
import { nameOfShared, SharedThingRow } from "./shared-thing-row";
import { useSharedSteps } from "./use-shared-steps";

type OpenedCollectionProps = {
    link: SharedLink;
    visitKey: string;
    collection: SharedCollection;
};

/** Everything that the owner shows in a collection. Visitors read it, and change nothing. */
export function OpenedCollection({
    link,
    visitKey,
    collection,
}: OpenedCollectionProps) {
    const {
        name,
        description,
        owner,
        changedAt,
        things,
        hasSteps,
        canEdit,
        canSaveCopy,
    } = collection;
    const steps = useSharedSteps(link, visitKey, collection);
    useWantedTap(visitKey, steps.isLoggedIn);

    return (
        <article className="flex w-full max-w-3xl flex-col gap-8">
            <header className="flex flex-col gap-3">
                <MainHeading
                    takesFocus
                    className="text-3xl wrap-anywhere sm:text-4xl"
                >
                    <span dir="auto">{name}</span>
                </MainHeading>

                {description && (
                    <p
                        dir="auto"
                        className="max-w-prose text-lg wrap-anywhere whitespace-pre-line"
                    >
                        {description}
                    </p>
                )}

                <div className="text-muted-foreground">
                    {owner && (
                        <p className="wrap-anywhere">
                            Shared by {owner.name}
                            {owner.username && ` (@${owner.username})`}
                        </p>
                    )}
                    <p>Last changed on {toLongDate(changedAt)}</p>
                </div>

                {(canSaveCopy || canEdit) && (
                    <div className="mt-1 flex flex-wrap gap-3">
                        {canSaveCopy && (
                            <SaveButton source={{ visitKey }} name={name} />
                        )}
                        {canEdit && <EditButton visitKey={visitKey} />}
                    </div>
                )}
            </header>

            {hasSteps && things.length > 0 && (
                <StepProgress
                    ticked={
                        things.filter(({ placeId }) =>
                            steps.ticked.includes(placeId),
                        ).length
                    }
                    all={things.length}
                    text={
                        steps.isLoggedIn
                            ? "Only you see your ticks."
                            : "Only you see your ticks. This browser remembers them."
                    }
                />
            )}

            {steps.error && (
                <Alert variant="error">{steps.error.message}</Alert>
            )}

            <VoteList place={{ visitKey }} />

            {things.length === 0 ? (
                <p className="text-lg text-muted-foreground">
                    Nothing is in this collection yet.
                </p>
            ) : (
                <SharedThings
                    visitKey={visitKey}
                    collection={collection}
                    steps={steps}
                />
            )}

            <footer className="flex flex-col items-start gap-4 border-t pt-6">
                <WrittenBySomeone />
                {!steps.isLoggedIn && (
                    <ButtonLink href="/signup" variant="outline">
                        Make your own collection
                    </ButtonLink>
                )}
            </footer>
        </article>
    );
}

type SharedThingsProps = Pick<
    OpenedCollectionProps,
    "visitKey" | "collection"
> & { steps: ReturnType<typeof useSharedSteps> };

function SharedThings({ visitKey, collection, steps }: SharedThingsProps) {
    const { things, hasSteps } = collection;
    const rows = toRows(collection);
    const work = useWork({ visitKey }).data;
    const order = rows.flatMap(({ thing }) => thing?.placeId ?? []);

    /** The sections that show only their heading. */
    const [closed, setClosed] = useState<string[]>([]);
    const [today] = useState(
        () =>
            momentIn(
                Intl.DateTimeFormat().resolvedOptions().timeZone,
                Date.now(),
            ).date,
    );

    // The browser looks for the section before the collection is here, so we do it once more.
    useEffect(() => {
        const sectionId = window.location.hash.slice(1);

        if (sectionId) {
            document.getElementById(sectionId)?.scrollIntoView();
        }
    }, []);

    const toggle = (sectionId: string) =>
        setClosed((closed) =>
            closed.includes(sectionId)
                ? closed.filter((id) => id !== sectionId)
                : [...closed, sectionId],
        );

    function toRow({ id, section, thing }: Row<SharedThing>) {
        if (section) {
            return (
                <li
                    key={id}
                    id={id}
                    className="scroll-mt-4 border-b px-3 pt-6 pb-1"
                >
                    <SectionHeading
                        title={section.title}
                        count={
                            things.filter(({ sectionId }) => sectionId === id)
                                .length
                        }
                        isOpen={!closed.includes(id)}
                        onToggle={() => toggle(id)}
                    />
                </li>
            );
        }

        if (!thing || closed.includes(thing.sectionId ?? "")) {
            return null;
        }

        return (
            <SharedThingRow
                key={id}
                visitKey={visitKey}
                thing={thing}
                canSaveCopy={collection.canSaveCopy}
                today={today}
                work={work}
                step={
                    hasSteps && (
                        <StepMark
                            number={order.indexOf(id) + 1}
                            name={nameOfShared(thing)}
                            isTicked={steps.ticked.includes(id)}
                            onChange={(isTicked) => steps.tick(id, isTicked)}
                        />
                    )
                }
            />
        );
    }

    return (
        <div>
            <WorkSummary
                place={{ visitKey }}
                work={work}
                nameOf={(placeId) => {
                    const thing = things.find(
                        (other) => other.placeId === placeId,
                    );

                    return thing ? nameOfShared(thing) : "Without a name";
                }}
                today={today}
                isOwner={false}
            />
            <ul className="-mx-3 flex flex-col">{rows.map(toRow)}</ul>
        </div>
    );
}
