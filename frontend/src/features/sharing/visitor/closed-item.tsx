import {
    CalendarClockIcon,
    CalendarXIcon,
    LockOpenIcon,
    type LucideIcon,
    ShieldAlertIcon,
    TimerIcon,
    UnlinkIcon,
    UnplugIcon,
} from "lucide-react";
import { GoogleAdvisory } from "@/components/google-advisory";
import { Message } from "@/components/message";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import type { ApiErrorCode } from "@/lib/api-client";
import { reloadPage } from "@/lib/fresh-page";

type Reason = { icon: LucideIcon; title: string; text: string };

/** The link does not open again, or only when its owner changes something. */
const closedReasons: Partial<Record<ApiErrorCode, Reason>> = {
    SHARED_ITEM_NOT_FOUND: {
        icon: UnlinkIcon,
        title: "This link does not exist",
        text: "Check that you have the complete address.",
    },
    SHARED_ITEM_TURNED_OFF: {
        icon: UnlinkIcon,
        title: "This link is turned off",
        text: "Ask the person who sent it for a new one.",
    },
    SHARED_ITEM_BLOCKED: {
        icon: ShieldAlertIcon,
        title: "VeryPlace turned off this link",
        text: "It may be harmful, so nobody can open it.",
    },
    SHARED_ITEM_DANGEROUS: {
        icon: ShieldAlertIcon,
        title: "This link may be dangerous",
        text: "The website behind it may try to steal your data or harm your device. Nobody can open the link as long as Google warns about this website.",
    },
    SHARED_ITEM_NOT_OPEN_YET: {
        icon: CalendarClockIcon,
        title: "This link is not open yet",
        text: "Its owner chose another day. Load the page again to see when it opens.",
    },
    SHARED_ITEM_EXPIRED: {
        icon: CalendarXIcon,
        title: "This link has expired",
        text: "Ask the person who sent it for a new one.",
    },
    SHARED_ITEM_USED_UP: {
        icon: UnlinkIcon,
        title: "This link is used up",
        text: "It was already opened as often as allowed. Ask the person who sent it for a new one.",
    },
    SECRET_ALREADY_OPENED: {
        icon: LockOpenIcon,
        title: "This secret was already opened",
        text: "It opens only one time, and is gone now. If that was not you, tell the person who sent it.",
    },
};

const TOO_MANY_TRIES: Reason = {
    icon: TimerIcon,
    title: "Too many tries",
    text: "Someone in your network opened too many links that do not exist. Try again in a few minutes.",
};

const NOT_AVAILABLE: Reason = {
    icon: UnplugIcon,
    title: "VeryPlace is not available",
    text: "We cannot open this link right now. Try again in a few minutes.",
};

export function isClosed(code: ApiErrorCode) {
    return code in closedReasons;
}

type ClosedItemProps = {
    problem: ApiErrorCode;
    /** When it takes the place of the button or the form. */
    takesFocus?: boolean;
};

/** In place of a shared item that does not open. */
export function ClosedItem({ problem, takesFocus }: ClosedItemProps) {
    const closed = closedReasons[problem];

    if (closed) {
        return (
            <Message {...closed} isBroken takesFocus={takesFocus}>
                <ButtonLink href="/" size="lg">
                    Go to the home page
                </ButtonLink>

                {problem === "SHARED_ITEM_DANGEROUS" && (
                    <GoogleAdvisory className="self-center" />
                )}
            </Message>
        );
    }

    const reason =
        problem === "TOO_MANY_REQUESTS" ? TOO_MANY_TRIES : NOT_AVAILABLE;

    return (
        <Message {...reason} isBroken>
            <Button size="lg" onClick={reloadPage}>
                Try again
            </Button>
        </Message>
    );
}
