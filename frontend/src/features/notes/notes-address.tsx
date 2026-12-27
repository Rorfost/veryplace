"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

const LIST = "/notes";

/** A place in the notes: the ID of a note, "new" for a new one, or nothing for the list. */
export type Place = string | undefined;

const addressOf = (place: Place) => (place ? `${LIST}/${place}` : LIST);

export function usePlace(): Place {
    const pathname = usePathname();

    return pathname.startsWith(`${LIST}/`)
        ? pathname.slice(LIST.length + 1)
        : undefined;
}

/**
 * Opens a place without asking the server for a page, because all of them are one screen. The list
 * keeps its folder and its tag, which are at the end of the address.
 *
 * @param options.replace true when the old place makes no sense anymore, such as "new"
 */
export function openPlace(place: Place, options?: { replace: boolean }) {
    const address = addressOf(place) + window.location.search;

    if (options?.replace) {
        window.history.replaceState(null, "", address);
    } else {
        window.history.pushState(null, "", address);
    }
}

type PlaceLinkProps = Omit<
    React.ComponentProps<typeof Link>,
    "href" | "prefetch" | "onNavigate"
> & { place: Place };

/** A normal link for a new tab, and "openPlace" for a normal click. */
export function PlaceLink({ place, ...props }: PlaceLinkProps) {
    return (
        <Link
            href={addressOf(place)}
            prefetch={false}
            onNavigate={(event) => {
                event.preventDefault();
                openPlace(place);
            }}
            {...props}
        />
    );
}
