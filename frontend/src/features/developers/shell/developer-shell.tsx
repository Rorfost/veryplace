"use client";

import Link from "next/link";
import {
    ActivityIcon,
    ArrowLeftIcon,
    BracesIcon,
    CompassIcon,
    PaletteIcon,
    WrenchIcon,
    WorkflowIcon,
} from "lucide-react";
import type { MenuPage } from "@/features/shell/menu-pages";
import { PageFrame } from "@/features/shell/page-frame";
import { PhoneBar } from "@/features/shell/phone-bar";
import { phoneBarItem } from "@/features/shell/phone-bar-item";
import { SideMenu, sideMenuItem } from "@/features/shell/side-menu";

const START_PAGE = "/developers/start";
const TITLE = "Developer mode";

const developerPages: MenuPage[] = [
    { address: START_PAGE, name: "Start", icon: CompassIcon },
    { address: "/developers/api", name: "API", icon: BracesIcon },
    { address: "/developers/live", name: "Live", icon: ActivityIcon },
    { address: "/developers/design", name: "Design", icon: PaletteIcon },
    { address: "/developers/tools", name: "Tools", icon: WrenchIcon },
    { address: "/developers/inside", name: "Inside", icon: WorkflowIcon },
];

/** A phone has no space for all of them. The start page leads to the others. */
const phonePages = developerPages.filter(
    ({ name }) => name !== "Live" && name !== "Inside",
);

/** Around every page of developer mode. */
export function DeveloperShell({ children }: { children: React.ReactNode }) {
    return (
        <PageFrame
            startPage={START_PAGE}
            title={TITLE}
            sideMenu={
                <SideMenu
                    startPage={START_PAGE}
                    title={TITLE}
                    pages={developerPages}
                >
                    <div className="p-2 lg:px-3 lg:pb-4">
                        <WayBack className={sideMenuItem} />
                    </div>
                </SideMenu>
            }
            phoneBar={
                <PhoneBar pages={phonePages}>
                    <WayBack className={phoneBarItem} />
                </PhoneBar>
            }
        >
            <div className="flex w-full max-w-5xl flex-1 flex-col">
                {children}
            </div>
        </PageFrame>
    );
}

function WayBack({ className }: { className: string }) {
    return (
        <Link
            href="/dashboard"
            aria-label="Back to VeryPlace"
            className={className}
        >
            <ArrowLeftIcon aria-hidden="true" className="size-5" />
            <span>
                <span className="max-lg:hidden">Back to </span>VeryPlace
            </span>
        </Link>
    );
}
