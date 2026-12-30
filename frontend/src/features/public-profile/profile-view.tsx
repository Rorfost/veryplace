import { cn } from "cn";
import { ArrowUpRightIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { UserTile } from "@/components/user-tile";
import { countOf } from "@/lib/count-of";
import { describeLink } from "./link-looks";
import type { ProfileLink, ProfileThing, PublicProfile } from "./queries";

type ProfileViewProps = {
    profile: PublicProfile;
    /** In the editor. Nothing in it opens, and the name is not the heading of the page. */
    isPreview?: boolean;
};

/** The page of a user, like a contact card: who it is, then the links and the things. */
export function ProfileView({ profile, isPreview = false }: ProfileViewProps) {
    const { name, username, photoUrl, about, links, things, thingsFirst } =
        profile;
    const Name = isPreview ? "p" : "h1";
    const Title = isPreview ? "p" : "h2";

    const linkPart = links.length > 0 && (
        <section key="links">
            <Title className="font-display text-xl font-bold tracking-tight">
                Links
            </Title>
            <ul className="mt-3 border-t">
                {links.map((link, index) => (
                    <LinkRow key={index} link={link} />
                ))}
            </ul>
        </section>
    );

    const thingPart = things.length > 0 && (
        <section key="things">
            <Title className="font-display text-xl font-bold tracking-tight">
                {things.every(({ kind }) => kind === "COLLECTION")
                    ? "Collections"
                    : "Shared"}
            </Title>
            {profile.layout === "CARDS" ? (
                <ul className="mt-4 grid gap-3 @md:grid-cols-2">
                    {things.map((thing) => (
                        <ThingCard key={thing.path} thing={thing} />
                    ))}
                </ul>
            ) : (
                <ul className="mt-3 border-t">
                    {things.map((thing) => (
                        <ThingRow key={thing.path} thing={thing} />
                    ))}
                </ul>
            )}
        </section>
    );

    return (
        <div
            // The browser then leaves out everything inside, also for the keyboard.
            inert={isPreview}
            className="@container flex w-full flex-col gap-10"
        >
            <header className="flex flex-col gap-5">
                <UserTile
                    name={name}
                    photoUrl={photoUrl}
                    className="size-24 text-5xl"
                />

                <div>
                    <Name
                        dir="auto"
                        className="font-display text-4xl font-bold tracking-tight wrap-anywhere @md:text-5xl"
                    >
                        {name}
                    </Name>
                    <p className="mt-1.5 text-lg wrap-anywhere text-muted-foreground">
                        @{username}
                    </p>
                </div>

                {about && (
                    <p
                        dir="auto"
                        className="max-w-prose text-lg wrap-anywhere whitespace-pre-line"
                    >
                        {about}
                    </p>
                )}
            </header>

            {thingsFirst ? [thingPart, linkPart] : [linkPart, thingPart]}

            {!links.length && !things.length && !about && (
                <p className="text-muted-foreground">
                    Nothing else is here yet.
                </p>
            )}
        </div>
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

function LinkRow({ link }: { link: ProfileLink }) {
    const { name, address, icon } = describeLink(link);
    const isWebsite = !link.url.startsWith("mailto:");

    return (
        <li className={row}>
            <IconBox icon={icon} />
            <div className="min-w-0 flex-1">
                <a
                    href={link.url}
                    // We do not know the website, so it learns nothing about the visitor or us.
                    rel="noreferrer nofollow ugc"
                    target={isWebsite ? "_blank" : undefined}
                    className={cn(opensEverywhere, "font-semibold")}
                >
                    <span dir="auto" className="wrap-anywhere">
                        {name}
                    </span>
                    {isWebsite && <span className="sr-only"> (new tab)</span>}
                </a>
                <p className="truncate text-muted-foreground">{address}</p>
            </div>
            <Arrow className="mr-2" />
        </li>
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
                <p className="text-sm text-muted-foreground first-letter:uppercase">
                    {fact}
                </p>
            </div>
            <Arrow className="mr-2" />
        </li>
    );
}

function ThingCard({ thing }: { thing: ProfileThing }) {
    const { icon, name, text, fact } = describe(thing);

    return (
        <li className="group relative flex min-h-40 flex-col rounded-xl border bg-card p-4 transition-colors duration-150 hover:border-input-hover motion-reduce:transition-none">
            <div className="flex items-start justify-between">
                <IconBox icon={icon} />
                <Arrow />
            </div>
            <a
                href={thing.path}
                className={cn(
                    opensEverywhere,
                    "mt-4 font-semibold after:rounded-xl",
                )}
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
            <p className="mt-auto pt-3 text-sm text-muted-foreground first-letter:uppercase">
                {fact}
            </p>
        </li>
    );
}
