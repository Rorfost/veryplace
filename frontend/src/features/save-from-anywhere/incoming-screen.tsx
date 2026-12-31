"use client";

import { useEffect } from "react";
import { LoadingIndicator } from "@/components/ui/spinner";
import { keepIncoming, readIncoming } from "./incoming-thing";

/** Takes what came with the address, and goes on. Without a login, it waits in this tab. */
export function IncomingScreen() {
    useEffect(() => {
        if (window.location.hash) {
            keepIncoming(readIncoming(window.location.hash, Date.now()));
        }

        // The address with the shared words must not stay in the history.
        window.location.replace("/save");
    }, []);

    return (
        <main className="grid min-h-dvh place-items-center p-6">
            <LoadingIndicator>Opening VeryPlace…</LoadingIndicator>
        </main>
    );
}
