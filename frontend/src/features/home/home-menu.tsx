"use client";

import { Suspense, use, useState } from "react";
import Link from "next/link";
import { CompassIcon, DownloadIcon, MenuIcon } from "lucide-react";
import { FullScreenMenu } from "@/components/full-screen-menu";
import { JumpLink } from "@/components/jump-link";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { chapters } from "./chapters";

const row =
    "flex min-h-12 items-center gap-3 rounded-sm text-lg font-medium focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring active:text-link";

const otherPages = [
    { address: "/discover", name: "Discover", icon: CompassIcon },
    { address: "/download", name: "Get the app", icon: DownloadIcon },
];

export function HomeMenu({ isLoggedIn }: { isLoggedIn: Promise<boolean> }) {
    const [isOpen, setIsOpen] = useState(false);
    const close = () => setIsOpen(false);

    return (
        <FullScreenMenu
            isOpen={isOpen}
            onOpenChange={setIsOpen}
            trigger={
                <Button
                    variant="ghost"
                    size="icon"
                    aria-label="Open menu"
                    className="xl:hidden"
                >
                    <MenuIcon aria-hidden="true" />
                </Button>
            }
        >
            <ul className="mt-4 divide-y border-b">
                {chapters.map(({ id, label }) => (
                    <li key={id}>
                        <JumpLink to={id} onClick={close} className={row}>
                            {label}
                        </JumpLink>
                    </li>
                ))}
                {otherPages.map(({ address, name, icon: Icon }) => (
                    <li key={address}>
                        <Link
                            href={address}
                            prefetch={false}
                            onClick={close}
                            className={row}
                        >
                            <span className="flex-1">{name}</span>
                            <Icon
                                aria-hidden="true"
                                className="size-5 text-muted-foreground"
                            />
                        </Link>
                    </li>
                ))}
            </ul>

            <div className="mt-auto flex flex-col gap-2.5 pt-6">
                <Suspense>
                    <MenuLinks isLoggedIn={isLoggedIn} onOpen={close} />
                </Suspense>
            </div>
        </FullScreenMenu>
    );
}

type MenuLinksProps = { isLoggedIn: Promise<boolean>; onOpen: () => void };

function MenuLinks({ isLoggedIn, onOpen }: MenuLinksProps) {
    if (use(isLoggedIn)) {
        return (
            <ButtonLink href="/dashboard" onClick={onOpen} size="lg">
                Open VeryPlace
            </ButtonLink>
        );
    }

    return (
        <>
            <ButtonLink href="/signup" onClick={onOpen} size="lg">
                Get started
            </ButtonLink>
            <ButtonLink
                href="/login"
                onClick={onOpen}
                size="lg"
                variant="outline"
            >
                Log in
            </ButtonLink>
        </>
    );
}
