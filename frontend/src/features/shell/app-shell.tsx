"use client";

import { FeedbackProvider } from "@/features/feedback/feedback-provider";
import { trashPage, useMenuPages } from "./menu-pages";
import { PageFrame } from "./page-frame";
import { PhoneAccount } from "./phone-account";
import { PhoneBar } from "./phone-bar";
import { PhoneMenu } from "./phone-menu";
import { PhoneSearchLink, SearchLink } from "./search-links";
import { SideMenu } from "./side-menu";
import { useSearchShortcut } from "./use-search-shortcut";
import { UserMenu } from "./user-menu";

const START_PAGE = "/dashboard";

/** The first pages of the menu. Together with "Menu", more do not fit on a small phone. */
const LINKS_IN_THE_BAR = 4;

/** Around every page after the login. */
export function AppShell({ children }: { children: React.ReactNode }) {
    useSearchShortcut();
    const menuPages = useMenuPages();

    return (
        <FeedbackProvider>
            <PageFrame
                startPage={START_PAGE}
                sideMenu={
                    <SideMenu
                        startPage={START_PAGE}
                        search={<SearchLink />}
                        pages={[...menuPages, trashPage]}
                    >
                        <UserMenu />
                    </SideMenu>
                }
                phoneTools={
                    <>
                        <PhoneSearchLink />
                        <PhoneAccount />
                    </>
                }
                phoneBar={
                    <PhoneBar pages={menuPages.slice(0, LINKS_IN_THE_BAR)}>
                        <PhoneMenu />
                    </PhoneBar>
                }
            >
                {children}
            </PageFrame>
        </FeedbackProvider>
    );
}
