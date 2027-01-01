import { cn } from "cn";
import { ArrowUpRightIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { UserTile } from "@/components/user-tile";
import { CollectionCover } from "@/features/collections/look/collection-cover";
import {
    CARD_GRID,
    cardCover,
    cardLink,
    CollectionCard,
} from "@/features/community/discover/collection-card";
import type { PublicCollection } from "@/features/community/queries";
import { countOf } from "@/lib/count-of";
import { describeLink } from "./link-looks";
import type { ProfileLink, ProfileThing, PublicProfile } from "./queries";

type ProfileViewProps = {
    profile: PublicProfile;
    /** In the editor. Nothing in it opens, and the name is not the heading of the page. */
    isPreview?: boolean;
    isLoggedIn?: boolean;
    /** What the user put on the page "Discover". It is here too, also without choosing it again. */
    published?: PublicCollection[];
    /** How many people follow the user, and so on. */
    numbers?: React.ReactNode;
    /** Such as "Follow". */
    actions?: React.ReactNode;
};

/** The page of a user, like in a social network: who it is at the top, then everything they share. */
export function ProfileView({
    profile,
    isPreview = false,
    isLoggedIn = false,
    published = [],
    numbers,
    actions,
}: ProfileViewProps) {
    const { name, username, photoUrl, about, links, things, thingsFirst } =
        profile;
    const Name = isPreview ? "p" : "h1";
    const Title = isPreview ? "p" : "h2";

    // The order of the user comes first. After it come the other public collections, the newest first.
    const publicOnes = new Map(published.map((item) => [item.path, item]));
    const shown = [
        ...things,
        ...published.filter(
            ({ path }) => !things.some((thing) => thing.path === path),
        ),
    ];
    const isOnlyCollections = things.every(({ kind }) => kind === "COLLECTION");

    return (
        <div
            // The browser then leaves out everything inside, also for the keyboard.
            inert={isPreview}
            className="@container w-full"
        >
            <header className="grid grid-cols-[auto_minmax(0,1fr)] items-center gap-x-4 gap-y-5 @2xl:grid-cols-[auto_minmax(0,1fr)_auto] @2xl:items-start @2xl:gap-x-12">
                <UserTile
                    name={name}
                    photoUrl={photoUrl}
                    className="size-20 text-4xl @2xl:row-span-2 @2xl:size-38 @2xl:text-6xl"
                />

                <div className="min-w-0 @2xl:pt-2">
                    <Name
                        dir="auto"
                        className="font-display text-2xl font-bold tracking-tight wrap-anywhere @2xl:text-3xl"
                    >
                        {name}
                    </Name>
                    <p className="wrap-anywhere text-muted-foreground">
                        @{username}
                    </p>
                </div>

                <div className="col-span-2 flex flex-col gap-3.5 empty:hidden @2xl:col-start-2 @2xl:row-start-2">
                    {numbers}

                    {about && (
                        <p
                            dir="auto"
                            className="max-w-prose wrap-anywhere whitespace-pre-line"
                        >
                            {about}
                        </p>
                    )}

                    {!thingsFirst && <Links links={links} />}
                </div>

                {actions && (
                    // On a phone, they are as wide as the screen. With more space, they stand next to the name.
                    <div className="col-span-2 flex gap-2 *:flex-1 @2xl:col-span-1 @2xl:col-start-3 @2xl:row-start-1 @2xl:pt-3 @2xl:*:flex-none">
                        {actions}
                    </div>
                )}
            </header>

            {shown.length > 0 && (
                <section className="mt-8 border-t pt-6 @2xl:mt-10">
                    <Title className="mb-5 text-lg font-semibold">
                        {isOnlyCollections ? "Collections" : "Shared"}
                    </Title>

                    {profile.layout === "CARDS" ? (
                        <ul className={CARD_GRID}>
                            {shown.map((thing) => {
                                const collection = publicOnes.get(thing.path);

                                return collection ? (
                                    <CollectionCard
                                        key={thing.path}
                                        collection={collection}
                                        isLoggedIn={isLoggedIn}
                                        hidesAuthor
                                    />
                                ) : (
                                    <ThingCard
                                        key={thing.path}
                                        thing={thing as ProfileThing}
                                    />
                                );
                            })}
                        </ul>
                    ) : (
                        <ul className="-mt-2">
                            {shown.map((thing) => (
                                <ThingRow
                                    key={thing.path}
                                    thing={
                                        "kind" in thing ? thing : toThing(thing)
                                    }
                                />
                            ))}
                        </ul>
                    )}
                </section>
            )}

            {thingsFirst && links.length > 0 && (
                <section className="mt-10 border-t pt-6">
                    <Title className="mb-4 text-lg font-semibold">Links</Title>
                    <Links links={links} />
                </section>
            )}
        </div>
    );
}

const toThing = (collection: PublicCollection): ProfileThing => ({
    ...collection,
    kind: "COLLECTION",
    text: collection.description,
});

/** Short, like below the name in a social network. The address says where each of them leads. */
function Links({ links }: { links: ProfileLink[] }) {
    if (links.length === 0) {
        return null;
    }

    return (
        <ul className="flex flex-wrap gap-x-5 gap-y-1.5">
            {links.map((link, index) => (
                <LinkItem key={index} link={link} />
            ))}
        </ul>
    );
}

function LinkItem({ link }: { link: ProfileLink }) {
    const { name, address, icon: Icon } = describeLink(link);
    const isWebsite = !link.url.startsWith("mailto:");

    return (
        <li className="min-w-0">
            <a
                href={link.url}
                title={address}
                // We do not know the website, so it learns nothing about the visitor or us.
                rel="noreferrer nofollow ugc"
                target={isWebsite ? "_blank" : undefined}
                className="flex min-h-8 max-w-full items-center gap-1.5 rounded-sm font-medium text-link underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring pointer-coarse:min-h-11"
            >
                <Icon aria-hidden="true" className="size-4.5 shrink-0" />
                <span dir="auto" className="truncate">
                    {name}
                </span>
                {isWebsite && <span className="sr-only"> (new tab)</span>}
            </a>
        </li>
    );
}

/** The whole row opens it, so a finger cannot miss it. */
const opensEverywhere =
    "outline-none after:absolute after:inset-0 after:rounded-lg focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-ring";

const row =
    "group relative flex min-h-18 items-center gap-4 border-b py-3.5 transition-colors duration-150 hover:bg-muted/60 motion-reduce:transition-none";

function Arrow({ className }: { className?: string }) {
    return (
        <ArrowUpRightIcon
            aria-hidden="true"
            className={cn(
                "size-5 shrink-0 text-muted-foreground transition-transform duration-200 ease-settle group-hover:translate-x-0.5 group-hover:-translate-y-0.5 motion-reduce:transition-none",
                className,
            )}
        />
    );
}

/** The name can be missing, and a collection says how much is in it. */
function describe({ kind, name, text, things }: ProfileThing) {
    const itemKind = toItemKind(kind);
    const isCollection = kind === "COLLECTION";

    return {
        icon: itemIcons[itemKind],
        name: name ?? `Empty ${itemKind}`,
        text,
        fact: isCollection
            ? things
                ? countOf(things, "thing")
                : "Empty"
            : itemKind,
    };
}

function ThingRow({ thing }: { thing: ProfileThing }) {
    const { icon, name, text, fact } = describe(thing);

    return (
        <li className={row}>
            <IconBox icon={icon} className="self-start" />
            <div className="min-w-0 flex-1">
                <a
                    href={thing.path}
                    className={cn(opensEverywhere, "font-semibold")}
                >
                    <span dir="auto" className="line-clamp-2 wrap-anywhere">
                        {name}
                    </span>
                </a>
                {text && (
                    <p
                        dir="auto"
                        className="line-clamp-2 wrap-anywhere text-muted-foreground"
                    >
                        {text}
                    </p>
                )}
                <p className="text-muted-foreground first-letter:uppercase">
                    {fact}
                </p>
            </div>
            <Arrow className="mr-2" />
        </li>
    );
}

/** Something that the user chose for this page. A collection has its cover, and everything else its icon. */
function ThingCard({ thing }: { thing: ProfileThing }) {
    const { icon: Icon, name, text, fact } = describe(thing);

    return (
        <li className="group relative flex min-w-0 flex-col">
            <div
                className={cn(
                    cardCover,
                    "grid place-items-center text-muted-foreground",
                )}
            >
                {thing.kind === "COLLECTION" ? (
                    <CollectionCover
                        pattern={thing.coverPattern}
                        pictureUrl={thing.coverUrl}
                        seed={thing.path}
                    />
                ) : (
                    <Icon aria-hidden="true" className="size-9" />
                )}
            </div>

            <h3 className="mt-3 leading-snug">
                <a href={thing.path} className={cardLink}>
                    <span dir="auto" className="line-clamp-2 wrap-anywhere">
                        {name}
                    </span>
                </a>
            </h3>
            {text && thing.kind !== "COLLECTION" && (
                <p
                    dir="auto"
                    className="mt-1 line-clamp-1 wrap-anywhere text-muted-foreground"
                >
                    {text}
                </p>
            )}
            <p className="mt-1 text-muted-foreground first-letter:uppercase">
                {fact}
            </p>
        </li>
    );
}
