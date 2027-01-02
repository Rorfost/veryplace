"use client";

import { Dialog } from "@base-ui/react/dialog";
import { XIcon } from "lucide-react";
import { Logo } from "@/components/logo";
import { Button } from "@/components/ui/button";

type FullScreenMenuProps = {
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
    /** The button that opens the menu. */
    trigger: React.ReactElement;
    children: React.ReactNode;
};

/** The menu for small screens. It comes from the top and fills the whole screen. */
export function FullScreenMenu({
    isOpen,
    onOpenChange,
    trigger,
    children,
}: FullScreenMenuProps) {
    return (
        <Dialog.Root open={isOpen} onOpenChange={onOpenChange}>
            <Dialog.Trigger render={trigger} />

            <Dialog.Portal>
                <Dialog.Popup
                    data-field="brand"
                    className="fixed inset-0 z-40 flex flex-col overflow-y-auto overscroll-contain px-5 pt-2.5 pb-[max(1.25rem,env(safe-area-inset-bottom))] outline-none transition-[clip-path] duration-400 ease-sweep [clip-path:inset(0)] data-ending-style:[clip-path:inset(0_0_100%_0)] data-starting-style:[clip-path:inset(0_0_100%_0)] motion-reduce:transition-none sm:px-8"
                >
                    <Dialog.Title className="sr-only">Menu</Dialog.Title>

                    <div className="flex items-center justify-between">
                        <Logo className="h-7 w-auto" />

                        <Dialog.Close
                            render={
                                <Button
                                    variant="ghost"
                                    size="icon"
                                    aria-label="Close menu"
                                    className="-mr-2"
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
