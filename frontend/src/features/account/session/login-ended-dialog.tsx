"use client";

import { useState } from "react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { buttonVariants } from "@/components/ui/button-variants";
import {
    Dialog,
    DialogClose,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { loginAddress } from "../next-page";

/** The page stays open behind it, so the user can still copy a text that was not saved. */
export function LoginEndedDialog() {
    const [isOpen, setIsOpen] = useState(true);
    const { pathname, search, hash } = window.location;

    return (
        <Dialog open={isOpen} onOpenChange={setIsOpen}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>Your login has ended</DialogTitle>
                    <DialogDescription>
                        Log in again to continue on this page. If you just wrote
                        something, copy it first.
                    </DialogDescription>
                </DialogHeader>

                <DialogFooter>
                    <DialogClose render={<Button variant="outline" />}>
                        Not now
                    </DialogClose>

                    {/* A normal link, so the browser forgets the old page. */}
                    <a
                        href={loginAddress(pathname + search + hash)}
                        className={cn(buttonVariants())}
                    >
                        Log in
                    </a>
                </DialogFooter>
            </DialogContent>
        </Dialog>
    );
}
