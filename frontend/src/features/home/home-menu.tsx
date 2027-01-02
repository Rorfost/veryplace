"use client";

import { Suspense, use, useState } from "react";
import Link from "next/link";
import { cn } from "cn";
import { MenuIcon } from "lucide-react";
import { FullScreenMenu, largeMenuWord } from "@/components/full-screen-menu";
import { JumpLink } from "@/components/jump-link";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { chapters } from "./chapters";

/** All of them fit on a small phone. */
const chapterSize = "text-[clamp(1.5rem,5svh,3.25rem)]";

export function HomeMenu({ isLoggedIn }: { isLoggedIn: Promise<boolean> }) {
    const [isOpen, setIsOpen] = useState(false);
    const close = () => setIsOpen(false);

    return (
        <FullScreenMenu
            isOpen={isOpen}
            onOpenChange={setIsOpen}
            from="top"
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
            <ul className="my-auto py-6">
                {chapters.map(({ id, label }) => (
                    <li key={id}>
                        <JumpLink
                            to={id}
                            onClick={close}
                            className={cn(largeMenuWord, chapterSize)}
                        >
                            {label}
                        </JumpLink>
                    </li>
                ))}
                <li>
                    <Link
                        href="/discover"
                        prefetch={false}
                        onClick={close}
                        className={cn(largeMenuWord, chapterSize)}
                    >
                        Discover
                    </Link>
                </li>
                <li>
                    <Link
                        href="/download"
                        prefetch={false}
                        onClick={close}
                        className={cn(largeMenuWord, chapterSize)}
                    >
                        Download
                    </Link>
                </li>
            </ul>

            <div className="flex flex-col gap-2.5">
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
