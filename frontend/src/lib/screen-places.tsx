"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

/** A place on a screen: the ID of an open thing, or nothing for the list. */
export type Place = string | undefined;

type PlaceLinkProps = Omit<
    React.ComponentProps<typeof Link>,
    "href" | "prefetch" | "onNavigate"
> & { place: Place };

/**
 * For a list and its open thing, such as "/notes" and "/notes/1". Both are one screen, so a place
 * opens without asking the server for a page.
 */
export function placesOf(list: `/${string}`) {
    const addressOf = (place: Place) => (place ? `${list}/${place}` : list);

    function usePlace(): Place {
        const pathname = usePathname();

        return pathname.startsWith(`${list}/`)
            ? pathname.slice(list.length + 1)
            : undefined;
    }

    /**
     * The list keeps its filters, which are at the end of the address.
     *
     * @param options.replace true when the old place makes no sense anymore, such as "new"
     */
    function openPlace(place: Place, options?: { replace: boolean }) {
        const address = addressOf(place) + window.location.search;

        if (options?.replace) {
            window.history.replaceState(null, "", address);
        } else {
            window.history.pushState(null, "", address);
        }
    }

    /** A normal link for a new tab, and "openPlace" for a normal click. */
    function PlaceLink({ place, ...props }: PlaceLinkProps) {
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

    return { usePlace, openPlace, PlaceLink };
}

/**
 * Changes what the list shows. The open thing stays open.
 *
 * @param options.replace true when the old choices make no sense anymore
 */
export function openChoices(
    choices: Record<string, string | undefined>,
    options?: { replace: boolean },
) {
    const chosen = Object.entries(choices).filter(
        (choice): choice is [string, string] => Boolean(choice[1]),
    );
    const { pathname } = window.location;
    const address =
        chosen.length > 0
            ? `${pathname}?${new URLSearchParams(chosen)}`
            : pathname;

    if (options?.replace) {
        window.history.replaceState(null, "", address);
    } else {
        window.history.pushState(null, "", address);
    }
}
