"use client";

import { FeedbackProvider } from "@/features/feedback/feedback-provider";
import { menuPages, trashPage } from "./menu-pages";
import { PageFrame } from "./page-frame";
import { PhoneBar } from "./phone-bar";
import { PhoneMenu } from "./phone-menu";
import { SideMenu } from "./side-menu";
import { UserMenu } from "./user-menu";

const START_PAGE = "/dashboard";

/** The first pages of the menu. Together with "Menu", more do not fit on a small phone. */
const LINKS_IN_THE_BAR = 4;

/** Around every page after the login. */
export function AppShell({ children }: { children: React.ReactNode }) {
    return (
        <FeedbackProvider>
            <PageFrame
                startPage={START_PAGE}
                sideMenu={
                    <SideMenu
                        startPage={START_PAGE}
                        pages={[...menuPages, trashPage]}
                    >
                        <UserMenu />
                    </SideMenu>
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
