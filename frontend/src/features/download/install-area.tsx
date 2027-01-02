"use client";

import { useState } from "react";
import { CircleCheckIcon, DownloadIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import {
    Dialog,
    DialogContent,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import type { Device } from "./device";
import { guides, InstallSteps } from "./install-steps";
import { useInstall } from "./use-install";

/** Here, no button can install an app. So the button says that it shows how. */
const BY_HAND: Device[] = ["iphone", "mac-safari"];

/** The one button that fits the device of the visitor. */
export function InstallArea({ device: fromServer }: { device: Device }) {
    const { device, isInApp, isInstalled, install } = useInstall(fromServer);
    const [showsSteps, setShowsSteps] = useState(false);

    if (isInApp || isInstalled) {
        return (
            <div role="status" className="mt-8">
                <p className="flex items-center gap-2.5 text-lg font-semibold">
                    <CircleCheckIcon
                        aria-hidden="true"
                        className="size-6 shrink-0 text-success"
                    />
                    {isInApp
                        ? "You are in the app now"
                        : "VeryPlace is installed"}
                </p>

                {isInApp ? (
                    <ButtonLink href="/dashboard" size="lg" className="mt-5">
                        Open your things
                    </ButtonLink>
                ) : (
                    <p className="mt-2 text-muted-foreground">
                        You find it with your other apps.
                    </p>
                )}
            </div>
        );
    }

    return (
        <div className="mt-8">
            <Button
                size="lg"
                className="max-sm:w-full"
                onClick={() => setShowsSteps(!install())}
            >
                <DownloadIcon aria-hidden="true" />
                {BY_HAND.includes(device)
                    ? "Show me how to install it"
                    : "Install VeryPlace"}
            </Button>

            <p className="mt-4 text-muted-foreground">
                Free, and ready in a few seconds. No app store.
            </p>

            <Dialog open={showsSteps} onOpenChange={setShowsSteps}>
                <DialogContent>
                    <DialogHeader>
                        <DialogTitle>Install VeryPlace</DialogTitle>
                        <p className="text-muted-foreground">
                            {guides[device].title}
                        </p>
                    </DialogHeader>
                    <InstallSteps device={device} />
                </DialogContent>
            </Dialog>
        </div>
    );
}
