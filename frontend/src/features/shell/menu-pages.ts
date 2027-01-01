import { usePathname } from "next/navigation";
import {
    CodeXmlIcon,
    CompassIcon,
    HouseIcon,
    type LucideIcon,
    SearchIcon,
    SettingsIcon,
    ShieldIcon,
    Trash2Icon,
    UserRoundIcon,
    UsersRoundIcon,
} from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { useNewSharedCount } from "@/features/access/queries";
import { useAccount } from "@/features/account/session/login-watcher";
import { isInsidePage } from "@/lib/page-address";

export type MenuPage = {
    address: string;
    name: string;
    icon: LucideIcon;
    /** The address of a start page is also the beginning of every other address. */
    isStartPage?: boolean;
    /** Another page that belongs to it, such as a second tab. */
    alsoAt?: string;
    /** False for a page that can lead somewhere else a moment later. */
    prefetch?: false;
    /** How many things on it are new. */
    news?: number;
};

const sharedPage: MenuPage = {
    address: "/shared",
    name: "Shared",
    icon: UsersRoundIcon,
};

/** The pages in the menu, the most important ones first. Add a page only when it works. */
export const menuPages: MenuPage[] = [
    { address: "/dashboard", name: "Home", icon: HouseIcon },
    {
        address: "/collections",
        name: "Collections",
        icon: itemIcons.collection,
    },
    { address: "/notes", name: "Notes", icon: itemIcons.note },
    { address: "/tasks", name: "Tasks", icon: itemIcons.task },
    sharedPage,
    { address: "/discover", name: "Discover", icon: CompassIcon },
    { address: "/bookmarks", name: "Bookmarks", icon: itemIcons.bookmark },
    { address: "/links", name: "Links", icon: itemIcons.link },
    { address: "/files", name: "Files", icon: itemIcons.file },
    { address: "/texts", name: "Texts", icon: itemIcons.text },
    { address: "/secrets", name: "Secrets", icon: itemIcons.secret },
];

/** The same pages, and how much is new on them. */
export function useMenuPages() {
    const news = useNewSharedCount();

    return menuPages.map((page) =>
        page === sharedPage ? { ...page, news } : page,
    );
}

/** Above the other pages. A phone has it at the top of every page. */
export const searchPage: MenuPage = {
    address: "/search",
    name: "Search",
    icon: SearchIcon,
};

/** After the other pages. A phone has it with the smaller links, because nobody needs it every day. */
export const trashPage: MenuPage = {
    address: "/trash",
    name: "Trash",
    icon: Trash2Icon,
};

/** Next to the name of the user, not between the other pages. */
export const userPages: MenuPage[] = [
    { address: "/profile", name: "Profile", icon: UserRoundIcon },
    { address: "/settings", name: "Settings", icon: SettingsIcon },
];

const adminPage: MenuPage = {
    address: "/admin",
    name: "Admin",
    icon: ShieldIcon,
};

const developerPage: MenuPage = {
    address: "/developers/start",
    name: "Developer mode",
    icon: CodeXmlIcon,
};

/** Only the people who can open the hidden pages see the links to them. */
export function useUserPages() {
    const { username, isAdmin, isDeveloper } = useAccount();
    const [profilePage, ...otherPages] = userPages;

    return [
        // The page that others see. While it is private, the proxy opens "/profile" in its place.
        {
            ...profilePage,
            address: username ? `/u/${username}` : profilePage.address,
            alsoAt: profilePage.address,
            prefetch: false as const,
        },
        ...otherPages,
        ...(isDeveloper ? [developerPage] : []),
        ...(isAdmin ? [adminPage] : []),
    ];
}

/** For "aria-current". The menu also marks a page while the user is on a page inside it. */
export function useCurrentMark() {
    const pathname = usePathname();

    return ({ address, isStartPage, alsoAt }: MenuPage) => {
        const isHere = isStartPage
            ? pathname === address || pathname === alsoAt
            : isInsidePage(pathname, address) ||
              (alsoAt !== undefined && isInsidePage(pathname, alsoAt));

        return isHere ? ("page" as const) : undefined;
    };
}
