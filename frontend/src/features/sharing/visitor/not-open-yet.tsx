import { useEffect, useState, useSyncExternalStore } from "react";
import { Fan, thingLeaves } from "@/components/fan";
import { MainHeading } from "@/components/main-heading";
import { Button } from "@/components/ui/button";
import { reloadPage } from "@/lib/fresh-page";
import { toDateAndTime } from "@/lib/long-date";
import { deviceTimeZone } from "@/lib/time-zones";

const MINUTE = 60 * 1000;
const ONE_DAY = 24 * 60 * MINUTE;

const neverChanges = () => () => {};

/**
 * Before the day that the owner chose. It says when, and nothing about what it is: no name, no kind
 * and no person.
 */
export function NotOpenYet({ opensAt }: { opensAt: string }) {
    // The server does not know the time zone of the visitor, so the text comes from the browser.
    const day = useSyncExternalStore(
        neverChanges,
        () => `${toDateAndTime(opensAt)} (${deviceTimeZone()})`,
        () => null,
    );
    const [isTime, setIsTime] = useState(false);

    useEffect(() => {
        const wait = Date.parse(opensAt) - Date.now();

        // Nobody keeps a page open for days, and a browser cannot wait that long.
        if (wait > ONE_DAY) {
            return;
        }

        const timer = setTimeout(() => setIsTime(true), Math.max(wait, 0));

        return () => clearTimeout(timer);
    }, [opensAt]);

    return (
        <div className="my-auto flex w-full max-w-xl flex-col items-center gap-6 text-center">
            <Fan leaves={thingLeaves(false)} className="[--leaf:4.5rem]" />

            <div className="flex flex-col gap-2" role="status">
                <MainHeading className="text-3xl text-balance sm:text-4xl">
                    {isTime ? "It is time" : "Something is waiting for you"}
                </MainHeading>
                <p className="min-h-14 text-lg text-balance text-muted-foreground">
                    {!isTime && day && (
                        <>
                            It opens on{" "}
                            <span className="font-semibold text-foreground">
                                {day}
                            </span>
                            .
                        </>
                    )}
                    {isTime && "You can open it now."}
                </p>
            </div>

            {isTime && (
                <Button size="lg" onClick={reloadPage}>
                    Open
                </Button>
            )}
        </div>
    );
}
