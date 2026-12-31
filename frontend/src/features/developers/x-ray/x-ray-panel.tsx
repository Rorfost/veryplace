"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { cn } from "cn";
import { ChevronDownIcon, ScanEyeIcon, Trash2Icon, XIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { countOf } from "@/lib/count-of";
import { type FinishedRequest, watchRequests } from "@/lib/request-log";
import { setXRay } from "./x-ray-switch";

type SeenRequest = FinishedRequest & { id: number };

/** A page with more requests than this has another problem. */
const MOST_REQUESTS = 50;

/** From here on, a person notices the wait. */
const SLOW_IN_MILLISECONDS = 1000;

/** A window above every page that shows what the page asks our backend. */
export default function XRayPanel() {
    const [requests, setRequests] = useState<SeenRequest[]>([]);
    const [isOpen, setIsOpen] = useState(true);
    const nextId = useRef(0);

    useEffect(
        () =>
            watchRequests((request) => {
                const id = nextId.current++;

                setRequests((seen) =>
                    [{ ...request, id }, ...seen].slice(0, MOST_REQUESTS),
                );
            }),
        [],
    );

    return (
        <>
            {/* The window covers the end of the page, so the page can scroll further. */}
            {isOpen && (
                <div
                    aria-hidden="true"
                    className="h-84 shrink-0 print:hidden"
                />
            )}

            <aside
                aria-label="X-ray"
                className="fixed right-3 bottom-19 z-30 flex w-[min(26rem,calc(100vw-1.5rem))] flex-col rounded-xl border bg-popover text-popover-foreground shadow-lg md:right-5 md:bottom-5 print:hidden"
            >
                <div className="flex items-center gap-1 py-1.5 pr-1.5 pl-3.5">
                    <ScanEyeIcon aria-hidden="true" className="size-5" />
                    <p className="mr-auto pl-1.5 font-semibold">
                        X-ray{" "}
                        <span className="font-normal text-muted-foreground tabular-nums">
                            {countOf(requests.length, "request")}
                        </span>
                    </p>
                    <Button
                        variant="ghost"
                        size="icon-sm"
                        aria-label="Empty the list"
                        onClick={() => setRequests([])}
                    >
                        <Trash2Icon aria-hidden="true" />
                    </Button>
                    <Button
                        variant="ghost"
                        size="icon-sm"
                        aria-label={
                            isOpen ? "Make it small" : "Show the requests"
                        }
                        aria-expanded={isOpen}
                        onClick={() => setIsOpen(!isOpen)}
                    >
                        <ChevronDownIcon
                            aria-hidden="true"
                            className={cn(!isOpen && "rotate-180")}
                        />
                    </Button>
                    <Button
                        variant="ghost"
                        size="icon-sm"
                        aria-label="Turn X-ray off"
                        onClick={() => setXRay(false)}
                    >
                        <XIcon aria-hidden="true" />
                    </Button>
                </div>

                {isOpen && (
                    <ul className="max-h-64 overflow-y-auto border-t">
                        {requests.length === 0 && (
                            <li className="px-4 py-3 text-muted-foreground">
                                Nothing yet. Open a page or change something.
                            </li>
                        )}
                        {requests.map((request) => (
                            <RequestRow key={request.id} request={request} />
                        ))}
                    </ul>
                )}
            </aside>
        </>
    );
}

function RequestRow({
    request: { method, path, status, milliseconds },
}: {
    request: SeenRequest;
}) {
    const isProblem = status === null || status >= 400;

    return (
        <li className="not-last:border-b">
            <Link
                href={`/developers/api?find=${encodeURIComponent(`${method} ${path.split("?")[0]}`)}`}
                prefetch={false}
                className="flex items-baseline gap-3 px-4 py-2 font-mono text-xs leading-relaxed hover:bg-muted focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring"
            >
                <span
                    className={cn(
                        "w-8 shrink-0 font-semibold tabular-nums",
                        isProblem ? "text-error" : "text-success",
                    )}
                >
                    {status ?? "None"}
                </span>
                <span className="min-w-0 flex-1 wrap-anywhere">
                    {method} {path}
                </span>
                <span
                    className={cn(
                        "shrink-0 text-muted-foreground tabular-nums",
                        milliseconds >= SLOW_IN_MILLISECONDS &&
                            "font-semibold text-warning",
                    )}
                >
                    {milliseconds} ms
                </span>
            </Link>
        </li>
    );
}
