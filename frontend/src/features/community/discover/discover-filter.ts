import { useSearchParams } from "next/navigation";
import { openChoices } from "@/lib/screen-places";
import type { DiscoverTab } from "../queries";

/** The names in the address, such as "?show=popular". */
const tabNames: Record<DiscoverTab, string | undefined> = {
    NEWEST: undefined,
    POPULAR: "popular",
    FOLLOWED: "following",
};

export type DiscoverFilter = { tab: DiscoverTab; search: string };

/** It is in the address, so somebody can share it and come back to it. */
export function useDiscoverFilter(): DiscoverFilter {
    const address = useSearchParams();
    const show = address.get("show");

    return {
        tab:
            show === tabNames.POPULAR
                ? "POPULAR"
                : show === tabNames.FOLLOWED
                  ? "FOLLOWED"
                  : "NEWEST",
        search: address.get("search") ?? "",
    };
}

export const openDiscover = ({ tab, search }: DiscoverFilter) =>
    openChoices({ show: tabNames[tab], search: search || undefined });

/** The page with what it finds for these words. */
export const discoverAddress = (search: string) =>
    `/discover?${new URLSearchParams({ search })}`;
