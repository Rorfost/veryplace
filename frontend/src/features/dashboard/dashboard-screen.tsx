"use client";

import { itemIcons } from "@/components/item-kinds";
import { Leaf, Shelf } from "@/components/leaf";
import { useAccount } from "@/features/account/session/login-watcher";
import { KeepGuestItems } from "@/features/sharing/guests/keep-guest-items";

/** Every place gets its real list when that part of VeryPlace is ready. */
const places = [
    { name: "Notes", icon: itemIcons.note },
    { name: "Tasks", icon: itemIcons.task },
    { name: "Bookmarks", icon: itemIcons.bookmark },
    { name: "Files", icon: itemIcons.file },
];

/** The first page after the login. It is simple, because there is nothing to show on it yet. */
export function DashboardScreen() {
    const firstName = useAccount().name.split(" ")[0];

    return (
        <>
            <h1 className="font-display text-5xl font-bold tracking-tight wrap-anywhere">
                {`Hello, ${firstName}`}
            </h1>

            <p className="mt-4 max-w-prose text-lg text-pretty text-muted-foreground">
                Your notes, tasks, bookmarks and files will get their place
                here.
            </p>

            <KeepGuestItems className="mt-10" />

            <ul className="mt-14 grid max-w-5xl grid-cols-2 gap-y-12 @4xl:grid-cols-4">
                {places.map(({ name, icon: Icon }) => (
                    <li key={name}>
                        <Shelf>
                            <Leaf position="low">
                                <Icon />
                            </Leaf>
                        </Shelf>

                        <p className="mt-5 font-display text-xl font-bold tracking-tight">
                            {name}
                        </p>
                    </li>
                ))}
            </ul>
        </>
    );
}
