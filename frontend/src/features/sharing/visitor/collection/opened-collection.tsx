import { useEffect, useState } from "react";
import { cn } from "cn";
import { PrinterIcon } from "lucide-react";
import { MainHeading } from "@/components/main-heading";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { EditButton } from "@/features/access/join/edit-button";
import { FollowButton } from "@/features/collections/follow/follow-button";
import { Cover } from "@/features/collections/look/cover";
import { GALLERY_GRID } from "@/features/collections/look/gallery";
import { picturesIn } from "@/features/collections/look/pictures";
import { PictureViewer } from "@/features/collections/look/picture-viewer";
import { NewsLine } from "@/features/collections/news/news-mark";
import { useNews } from "@/features/collections/news/use-news";
import {
    type Row,
    toGroups,
    toRows,
} from "@/features/collections/open-collection/rows";
import { SectionHeading } from "@/features/collections/open-collection/section-heading";
import { StepMark } from "@/features/collections/steps/step-mark";
import { StepProgress } from "@/features/collections/steps/step-progress";
import { VisitedCollection } from "@/features/community/visited-collection";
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
import {
    DownloadButton,
    nameOfShared,
    SharedThingRow,
} from "./shared-thing-row";
import { useSharedSteps } from "./use-shared-steps";
import { VisitorPrintScreen } from "./visitor-print-screen";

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
    const news = useNews(Object.values(link).join("/"), collection);
    const [isPrinting, setIsPrinting] = useState(false);
    useWantedTap(steps.isLoggedIn, visitKey);

    if (isPrinting) {
        return (
            <VisitorPrintScreen
                visitKey={visitKey}
                collection={collection}
                onBack={() => setIsPrinting(false)}
            />
        );
    }

    return (
        <article
            className={cn(
                "@container flex w-full flex-col gap-8",
                // Pictures need more space than lines of text.
                collection.look === "GALLERY" ? "max-w-5xl" : "max-w-3xl",
            )}
        >
            {collection.cover && <Cover cover={collection.cover} />}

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

                <VisitedCollection
                    visitKey={visitKey}
                    isLoggedIn={steps.isLoggedIn}
                >
                    {owner && (
                        <p className="wrap-anywhere text-muted-foreground">
                            Shared by {owner.name}
                            {owner.username && ` (@${owner.username})`}
                        </p>
                    )}
                </VisitedCollection>

                <p className="text-muted-foreground">
                    Last changed on {toLongDate(changedAt)}
                </p>

                <div className="mt-1 flex flex-wrap gap-3">
                    {canSaveCopy && (
                        <SaveButton source={{ visitKey }} name={name} />
                    )}
                    {canEdit && <EditButton visitKey={visitKey} />}
                    <FollowButton
                        place={{ visitKey }}
                        isFollowing={collection.isFollowing}
                        isLoggedIn={steps.isLoggedIn}
                    />
                    {things.length > 0 && (
                        <Button
                            variant="ghost"
                            onClick={() => setIsPrinting(true)}
                        >
                            <PrinterIcon aria-hidden="true" />
                            Print
                        </Button>
                    )}
                </div>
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
                    news={news}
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
> & {
    steps: ReturnType<typeof useSharedSteps>;
    news: ReturnType<typeof useNews>;
};

function SharedThings({
    visitKey,
    collection,
    steps,
    news,
}: SharedThingsProps) {
    const { things, hasSteps, picturesAddress } = collection;
    const isGallery = collection.look === "GALLERY";
    const [openPicture, setOpenPicture] = useState<string>();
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

    const isOpen = ({ thing }: Row<SharedThing>) =>
        !closed.includes(thing?.sectionId ?? "");

    // Not the ones in a closed section, because nobody sees them on the page.
    const pictures = isGallery
        ? picturesIn(
              rows.filter(isOpen).flatMap(({ thing }) => thing ?? []),
              (fileId) => `${picturesAddress}files/${fileId}`,
          )
        : [];

    function toRow(row: Row<SharedThing>) {
        const { id, section, thing } = row;

        if (section) {
            const Tag = isGallery ? "div" : "li";

            return (
                <Tag
                    key={id}
                    id={id}
                    className={cn(
                        "scroll-mt-4 border-b pt-6 pb-1",
                        !isGallery && "px-3",
                    )}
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
                </Tag>
            );
        }

        if (!thing || !isOpen(row)) {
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
                isNew={news.isNew(thing)}
                card={
                    isGallery
                        ? {
                              picture: pictures.find(
                                  (picture) => picture.id === id,
                              ),
                              onOpenPicture: () => setOpenPicture(id),
                          }
                        : undefined
                }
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
            <NewsLine count={news.count} />

            {isGallery ? (
                toGroups(rows).map(({ section, things }) => (
                    <section
                        key={section?.id ?? "start"}
                        className="not-first:mt-2"
                    >
                        {section && toRow({ id: section.id, section })}
                        {things.some(isOpen) && (
                            <ul className={cn(GALLERY_GRID, "py-3")}>
                                {things.map(toRow)}
                            </ul>
                        )}
                    </section>
                ))
            ) : (
                <ul className="-mx-3 flex flex-col">{rows.map(toRow)}</ul>
            )}

            <PictureViewer
                pictures={pictures}
                openId={openPicture}
                onChange={setOpenPicture}
                renderAction={(placeId) => {
                    const thing = things.find(
                        (other) => other.placeId === placeId,
                    )!;

                    return (
                        <DownloadButton
                            visitKey={visitKey}
                            fileId={thing.id}
                            name={nameOfShared(thing)}
                        />
                    );
                }}
            />
        </div>
    );
}
