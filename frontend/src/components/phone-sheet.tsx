"use client";

import { Dialog } from "@base-ui/react/dialog";
import { XIcon } from "lucide-react";
import { Button } from "@/components/ui/button";

type PhoneSheetProps = {
    title: string;
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
    /** The button that opens the sheet. */
    trigger: React.ReactElement;
    children: React.ReactNode;
};

/** Comes up from the bottom of a phone, where the thumb is. The page stays visible behind it. */
export function PhoneSheet({
    title,
    isOpen,
    onOpenChange,
    trigger,
    children,
}: PhoneSheetProps) {
    return (
        <Dialog.Root open={isOpen} onOpenChange={onOpenChange}>
            <Dialog.Trigger render={trigger} />

            <Dialog.Portal>
                <Dialog.Backdrop className="fixed inset-0 z-40 bg-scrim transition-opacity duration-300 data-ending-style:opacity-0 data-starting-style:opacity-0 motion-reduce:transition-none" />
                <Dialog.Popup className="fixed inset-x-0 bottom-0 z-40 mx-auto flex max-h-[85dvh] max-w-lg flex-col overflow-y-auto overscroll-contain rounded-t-2xl bg-popover px-4 pb-[max(1.25rem,env(safe-area-inset-bottom))] text-popover-foreground shadow-overlay outline-none transition-[translate] duration-350 ease-settle data-ending-style:translate-y-full data-starting-style:translate-y-full motion-reduce:transition-none">
                    <div className="sticky top-0 z-10 flex items-center justify-between bg-popover pt-3 pb-2 pl-2">
                        <Dialog.Title className="font-display text-xl font-bold tracking-tight">
                            {title}
                        </Dialog.Title>
                        <Dialog.Close
                            aria-label="Close"
                            className="text-muted-foreground"
                            render={<Button variant="ghost" size="icon" />}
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
