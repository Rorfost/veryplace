import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { ArrowLeftIcon } from "lucide-react";
import { BackLink } from "@/components/back-link";
import { COLLECTION_PARAM } from "./describe-thing";
import { useCollection, useCollections } from "./queries";

/** The collection where the user comes from. It is in the address, such as "?collection=1". */
export function useCollectionInAddress() {
    const id = useSearchParams().get(COLLECTION_PARAM) ?? undefined;
    const collections = useCollections();
    const own = collections.data?.find((collection) => collection.id === id);

    // It can also be a collection that somebody shares with the user.
    const isNotMine = collections.data !== undefined && !own;
    const shared = useCollection(isNotMine ? id : undefined);
    const collection = own ?? shared.data;

    // Another device may have deleted it.
    const isGone = isNotMine && shared.isError;

    return id && !isGone
        ? {
              id,
              name: collection?.name ?? "Collection",
              href: `/collections/${id}`,
          }
        : undefined;
}

/** Where the things of other people are. */
const SHARED_LIST = { href: "/shared", name: "Shared" };

type BackToListProps = {
    href: string;
    /** True for something of another person. */
    isFromOthers?: boolean;
    /** The name of the list, such as "Files". */
    children: string;
};

/** Leads to the collection where the user comes from, or else to the list. */
export function BackToList({
    href,
    isFromOthers = false,
    children,
}: BackToListProps) {
    const collection = useCollectionInAddress();
    const place = collection ?? (isFromOthers ? SHARED_LIST : undefined);

    return (
        <BackLink href={place?.href ?? href}>
            {place?.name ?? children}
        </BackLink>
    );
}

const toolbarLook =
    "flex min-h-control min-w-0 items-center gap-2 rounded-lg px-2 font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring lg:hidden";

type BackInToolbarProps = {
    /** Opens the list. */
    PlaceLink: React.ComponentType<{
        place: undefined;
        className: string;
        children: React.ReactNode;
    }>;
    /** True for something of another person. */
    isFromOthers?: boolean;
    /** The name of the list, such as "Notes". */
    children: string;
};

/** The same above an open note or task. Only a phone needs it, because a large screen also shows the list. */
export function BackInToolbar({
    PlaceLink,
    isFromOthers = false,
    children,
}: BackInToolbarProps) {
    const collection = useCollectionInAddress();
    const place = collection ?? (isFromOthers ? SHARED_LIST : undefined);
    const icon = (
        <ArrowLeftIcon aria-hidden="true" className="size-5 shrink-0" />
    );

    return place ? (
        <Link href={place.href} className={toolbarLook}>
            {icon}
            <span dir="auto" className="truncate">
                {place.name}
            </span>
        </Link>
    ) : (
        <PlaceLink place={undefined} className={toolbarLook}>
            {icon}
            {children}
        </PlaceLink>
    );
}
