"use client";

import { Suspense, use, useState } from "react";
import { Dialog } from "@base-ui/react/dialog";
import { MenuIcon, XIcon } from "lucide-react";
import { Logo } from "@/components/logo";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { chapters } from "./chapters";

/** The menu for small screens. It fills the whole screen with large words. */
export function HomeMenu({ isLoggedIn }: { isLoggedIn: Promise<boolean> }) {
    const [isOpen, setIsOpen] = useState(false);
    const close = () => setIsOpen(false);

    return (
        <Dialog.Root open={isOpen} onOpenChange={setIsOpen}>
            <Dialog.Trigger
                render={
                    <Button
                        variant="ghost"
                        size="icon"
                        aria-label="Open menu"
                        className="lg:hidden"
                    />
                }
            >
                <MenuIcon aria-hidden="true" />
            </Dialog.Trigger>

            <Dialog.Portal>
                <Dialog.Popup
                    data-block="cobalt"
                    className="fixed inset-0 z-40 flex flex-col overflow-y-auto px-5 pt-2.25 pb-7 outline-none transition-[clip-path] duration-500 ease-sweep [clip-path:inset(0)] data-ending-style:[clip-path:inset(0_0_100%_0)] data-starting-style:[clip-path:inset(0_0_100%_0)] motion-reduce:transition-none sm:px-6"
                >
                    <Dialog.Title className="sr-only">Menu</Dialog.Title>

                    <div className="flex items-center justify-between">
                        <Logo tone="cloud" className="h-6.5 w-auto" />

                        <Dialog.Close
                            render={
                                <Button
                                    variant="ghost"
                                    size="icon"
                                    aria-label="Close menu"
                                    className="-mr-2 text-inherit not-data-disabled:hover:bg-(--vp-cloud)/15"
                                />
                            }
                        >
                            <XIcon aria-hidden="true" />
                        </Dialog.Close>
                    </div>

                    <ul className="my-auto py-6">
                        {chapters.map(({ id, label }) => (
                            <li key={id}>
                                <a
                                    href={`#${id}`}
                                    onClick={close}
                                    className="inline-block rounded-sm font-display text-[clamp(2.75rem,10svh,4rem)] leading-[1.08] font-bold tracking-[-0.03em] focus-visible:outline-2"
                                >
                                    {label}
                                </a>
                            </li>
                        ))}
                    </ul>

                    <div className="flex flex-col gap-2.5">
                        <Suspense>
                            <MenuLinks isLoggedIn={isLoggedIn} onOpen={close} />
                        </Suspense>
                    </div>
                </Dialog.Popup>
            </Dialog.Portal>
        </Dialog.Root>
    );
}

const mainLink =
    "bg-(--vp-cloud) text-brand not-data-disabled:hover:bg-(--vp-cloud)/90";

type MenuLinksProps = { isLoggedIn: Promise<boolean>; onOpen: () => void };

function MenuLinks({ isLoggedIn, onOpen }: MenuLinksProps) {
    if (use(isLoggedIn)) {
        return (
            <ButtonLink
                href="/dashboard"
                onClick={onOpen}
                size="lg"
                className={mainLink}
            >
                Open VeryPlace
            </ButtonLink>
        );
    }

    return (
        <>
            <ButtonLink
                href="/signup"
                onClick={onOpen}
                size="lg"
                className={mainLink}
            >
                Create your account
            </ButtonLink>
            <ButtonLink
                href="/login"
                onClick={onOpen}
                size="lg"
                variant="ghost"
                className="border-current/50 text-inherit not-data-disabled:hover:bg-(--vp-cloud)/15"
            >
                Log in
            </ButtonLink>
        </>
    );
}
