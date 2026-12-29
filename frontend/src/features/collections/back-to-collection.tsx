import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { ArrowLeftIcon } from "lucide-react";
import { BackLink } from "@/components/back-link";
import { COLLECTION_PARAM } from "./describe-thing";
import { useCollections } from "./queries";

/** The collection where the user comes from. It is in the address, such as "?collection=1". */
export function useCollectionInAddress() {
    const id = useSearchParams().get(COLLECTION_PARAM) ?? undefined;
    const collections = useCollections();
    const collection = collections.data?.find(
        (collection) => collection.id === id,
    );

    // Another device may have deleted it.
    const isGone = collections.data !== undefined && !collection;

    return id && !isGone
        ? {
              id,
              name: collection?.name ?? "Collection",
              href: `/collections/${id}`,
          }
        : undefined;
}

type BackToListProps = {
    href: string;
    /** The name of the list, such as "Files". */
    children: string;
};

/** Leads to the collection where the user comes from, or else to the list. */
export function BackToList({ href, children }: BackToListProps) {
    const collection = useCollectionInAddress();

    return (
        <BackLink href={collection?.href ?? href}>
            {collection?.name ?? children}
        </BackLink>
    );
}

const toolbarLook =
    "flex min-h-11 min-w-0 items-center gap-2 rounded-lg px-2 font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring lg:hidden";

type BackInToolbarProps = {
    /** Opens the list. */
    PlaceLink: React.ComponentType<{
        place: undefined;
        className: string;
        children: React.ReactNode;
    }>;
    /** The name of the list, such as "Notes". */
    children: string;
};

/** The same above an open note or task. Only a phone needs it, because a large screen also shows the list. */
export function BackInToolbar({ PlaceLink, children }: BackInToolbarProps) {
    const collection = useCollectionInAddress();
    const icon = (
        <ArrowLeftIcon aria-hidden="true" className="size-5 shrink-0" />
    );

    return collection ? (
        <Link href={collection.href} className={toolbarLook}>
            {icon}
            <span dir="auto" className="truncate">
                {collection.name}
            </span>
        </Link>
    ) : (
        <PlaceLink place={undefined} className={toolbarLook}>
            {icon}
            {children}
        </PlaceLink>
    );
}
