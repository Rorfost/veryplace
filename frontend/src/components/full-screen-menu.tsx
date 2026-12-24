"use client";

import { Dialog } from "@base-ui/react/dialog";
import { cn } from "cn";
import { XIcon } from "lucide-react";
import { Logo } from "@/components/logo";
import { Button } from "@/components/ui/button";

/** For the links in this menu. Add a size that fits the number of links. */
export const largeMenuWord =
    "group inline-block rounded-sm font-display leading-[1.08] font-bold tracking-[-0.03em] focus-visible:outline-2";

type FullScreenMenuProps = {
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
    /** The button that opens the menu. */
    trigger: React.ReactElement;
    /** The side where the trigger is. The menu comes from there. */
    from: "top" | "bottom";
    children: React.ReactNode;
};

/** The menu for small screens. It fills the whole screen with large words. */
export function FullScreenMenu({
    isOpen,
    onOpenChange,
    trigger,
    from,
    children,
}: FullScreenMenuProps) {
    return (
        <Dialog.Root open={isOpen} onOpenChange={onOpenChange}>
            <Dialog.Trigger render={trigger} />

            <Dialog.Portal>
                <Dialog.Popup
                    data-block="cobalt"
                    className={cn(
                        "fixed inset-0 z-40 flex flex-col overflow-y-auto overscroll-contain px-5 pt-2.25 pb-7 outline-none transition-[clip-path] duration-500 ease-sweep [clip-path:inset(0)] motion-reduce:transition-none sm:px-6",
                        from === "top"
                            ? "data-ending-style:[clip-path:inset(0_0_100%_0)] data-starting-style:[clip-path:inset(0_0_100%_0)]"
                            : "data-ending-style:[clip-path:inset(100%_0_0_0)] data-starting-style:[clip-path:inset(100%_0_0_0)]",
                    )}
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

                    {children}
                </Dialog.Popup>
            </Dialog.Portal>
        </Dialog.Root>
    );
}
