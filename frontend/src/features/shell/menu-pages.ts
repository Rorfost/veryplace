import { usePathname } from "next/navigation";
import { LayoutDashboardIcon, type LucideIcon } from "lucide-react";
import { isInsidePage } from "@/lib/page-address";

type MenuPage = {
    address: string;
    name: string;
    /** For tablets and phones. The menu on a desktop has words only. */
    icon: LucideIcon;
};

/** The pages in the menu, the most important ones first. Add a page only when it works. */
export const menuPages: MenuPage[] = [
    { address: "/dashboard", name: "Dashboard", icon: LayoutDashboardIcon },
];

/** For "aria-current". The menu also marks a page while the user is on a page inside it. */
export function useCurrentMark() {
    const pathname = usePathname();

    return ({ address }: MenuPage) =>
        isInsidePage(pathname, address) ? ("page" as const) : undefined;
}
