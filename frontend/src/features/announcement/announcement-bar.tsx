"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { XIcon } from "lucide-react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { StatusIcon } from "@/components/ui/status-icon";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withStorage } from "@/lib/storage";

export const ANNOUNCEMENT_KEY = ["announcement"];

/** The browser remembers which message was closed. A new one has another time, so it shows again. */
const CLOSED_KEY = "veryplace-closed-message";

const FIVE_MINUTES = 5 * 60 * 1000;

/** The message of our team to everybody, at the top of every page. On most days there is none. */
export function AnnouncementBar() {
    const { data } = useQuery<ApiAnswer<"get", "/announcement">, ApiError>({
        queryKey: ANNOUNCEMENT_KEY,
        queryFn: ({ signal }) => api.get("/announcement", { signal }),
        staleTime: FIVE_MINUTES,
        // Without an answer, the page simply has no message.
        retry: false,
    });
    const [closed, setClosed] = useState<string>();
    const message = data?.announcement;

    const isClosed =
        message &&
        (closed === message.createdAt ||
            withStorage((storage) => storage.getItem(CLOSED_KEY)) ===
                message.createdAt);

    if (!message || isClosed) {
        return null;
    }

    function close(createdAt: string) {
        setClosed(createdAt);
        withStorage((storage) => storage.setItem(CLOSED_KEY, createdAt));
    }

    const isWarning = message.kind === "WARNING";

    return (
        <aside
            aria-label="Message from VeryPlace"
            className={cn(
                "relative z-20 flex items-start gap-3 px-5 py-2.5 md:px-8 print:hidden",
                isWarning ? "bg-warning-soft" : "bg-info-soft",
            )}
        >
            <StatusIcon
                status={isWarning ? "warning" : "info"}
                className="mt-1.5"
            />
            <p
                role="status"
                dir="auto"
                className="min-w-0 flex-1 py-1 text-pretty wrap-anywhere"
            >
                {message.text}
            </p>
            <Button
                variant="ghost"
                size="icon-sm"
                aria-label="Close this message"
                onClick={() => close(message.createdAt)}
            >
                <XIcon aria-hidden="true" />
            </Button>
        </aside>
    );
}
