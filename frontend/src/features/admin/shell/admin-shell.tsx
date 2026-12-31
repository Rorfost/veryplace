"use client";

import Link from "next/link";
import {
    ArrowLeftIcon,
    ChartNoAxesColumnIcon,
    FlagIcon,
    LockKeyholeIcon,
    ServerIcon,
    UsersRoundIcon,
} from "lucide-react";
import { Spinner } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import type { MenuPage } from "@/features/shell/menu-pages";
import { PageFrame } from "@/features/shell/page-frame";
import { PhoneBar } from "@/features/shell/phone-bar";
import { phoneBarItem } from "@/features/shell/phone-bar-item";
import { SideMenu, sideMenuItem } from "@/features/shell/side-menu";
import { useLockAdminArea } from "../access/admin-access";
import { RefreshButton } from "./refresh-button";

const START_PAGE = "/admin";
const TITLE = "Admin area";

/** Add a page only when it works. */
const adminPages: MenuPage[] = [
    {
        address: START_PAGE,
        name: "Overview",
        icon: ChartNoAxesColumnIcon,
        isStartPage: true,
        alsoAt: "/admin/numbers",
    },
    { address: "/admin/reports", name: "Reports", icon: FlagIcon },
    { address: "/admin/users", name: "Users", icon: UsersRoundIcon },
    { address: "/admin/system", name: "System", icon: ServerIcon },
];

/** Around every page of the admin area. It has its own menu, so nobody mixes it up with the app. */
export function AdminShell({ children }: { children: React.ReactNode }) {
    return (
        <PageFrame
            startPage={START_PAGE}
            title={TITLE}
            sideMenu={
                <SideMenu
                    startPage={START_PAGE}
                    title={TITLE}
                    pages={adminPages}
                >
                    <div className="flex flex-col gap-1 p-2 lg:px-3 lg:pb-4">
                        <WaysOut className={sideMenuItem} />
                    </div>
                </SideMenu>
            }
            phoneBar={
                <PhoneBar pages={adminPages}>
                    <WaysOut className={phoneBarItem} />
                </PhoneBar>
            }
        >
            {/* The button stands next to the heading of every page. */}
            <div className="relative flex w-full max-w-5xl flex-1 flex-col">
                <RefreshButton />
                {children}
            </div>
        </PageFrame>
    );
}

function WaysOut({ className }: { className: string }) {
    const lock = useLockAdminArea();

    function lockArea() {
        if (lock.isPending) {
            return;
        }

        lock.mutate(undefined, {
            onError: (error) =>
                toast.add({
                    type: "error",
                    title: "The admin area is still open",
                    description: error.message,
                }),
        });
    }

    return (
        <>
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

            <button
                aria-busy={lock.isPending}
                onClick={lockArea}
                className={className}
            >
                {lock.isPending ? (
                    <Spinner />
                ) : (
                    <LockKeyholeIcon aria-hidden="true" className="size-5" />
                )}
                Lock
            </button>
        </>
    );
}
