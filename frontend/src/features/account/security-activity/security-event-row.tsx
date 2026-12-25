import {
    AtSignIcon,
    CircleDotIcon,
    KeyRoundIcon,
    LogInIcon,
    LogOutIcon,
    type LucideIcon,
    MailIcon,
    RotateCcwIcon,
    Trash2Icon,
} from "lucide-react";
import type { BlockColor } from "@/components/tile";
import { toDeviceName } from "../device-name";
import type { SecurityEvent } from "../queries";

type Look = { text: string; Icon: LucideIcon; color: BlockColor };

const LOGIN = { Icon: LogInIcon, color: "sky" } as const;
const LOGOUT = { Icon: LogOutIcon, color: "mist" } as const;

/** Someone who wants to take over the account needs one of these, so they stand out. */
const CHANGE = { color: "cobalt" } as const;

const LOOKS: Record<SecurityEvent["kind"], Look> = {
    LOGGED_IN_WITH_PASSWORD: { ...LOGIN, text: "Logged in" },
    LOGGED_IN_WITH_GOOGLE: { ...LOGIN, text: "Logged in with Google" },
    LOGGED_OUT: { ...LOGOUT, text: "Logged out" },
    DEVICE_LOGGED_OUT: { ...LOGOUT, text: "Logged out another device" },
    OTHER_DEVICES_LOGGED_OUT: {
        ...LOGOUT,
        text: "Logged out all other devices",
    },
    PASSWORD_CHANGED: {
        ...CHANGE,
        Icon: KeyRoundIcon,
        text: "Changed the password",
    },
    PASSWORD_RESET: {
        ...CHANGE,
        Icon: KeyRoundIcon,
        text: "Chose a new password with a link from an email",
    },
    EMAIL_CHANGE_REQUESTED: {
        ...CHANGE,
        Icon: MailIcon,
        text: "Asked for a new email address",
    },
    EMAIL_CHANGED: {
        ...CHANGE,
        Icon: MailIcon,
        text: "Changed the email address",
    },
    EMAIL_CHANGE_UNDONE: {
        ...CHANGE,
        Icon: MailIcon,
        text: "Took the account back with the old email address",
    },
    GOOGLE_CONNECTED: {
        ...CHANGE,
        Icon: LogInIcon,
        text: "Added the login with Google",
    },
    USERNAME_CHANGED: {
        ...CHANGE,
        Icon: AtSignIcon,
        text: "Changed the username",
    },
    ACCOUNT_DELETED: {
        ...CHANGE,
        Icon: Trash2Icon,
        text: "Deleted the account",
    },
    ACCOUNT_RESTORED: {
        ...CHANGE,
        Icon: RotateCcwIcon,
        text: "Restored the account",
    },
};

/** An open page can be older than the backend, and then it does not know the newest kinds. */
const UNKNOWN: Look = {
    ...CHANGE,
    Icon: CircleDotIcon,
    text: "Changed something else",
};

const SEVEN_DAYS = 7 * 24 * 60 * 60 * 1000;

type SecurityEventRowProps = {
    event: SecurityEvent;
    /** When the list arrived, in milliseconds. */
    now: number;
};

export function SecurityEventRow({ event, now }: SecurityEventRowProps) {
    const { text, Icon, color } = LOOKS[event.kind] ?? UNKNOWN;

    const canTakeBack =
        event.kind === "EMAIL_CHANGED" &&
        now - Date.parse(event.createdAt) < SEVEN_DAYS;

    return (
        <li className="flex gap-4">
            <span
                aria-hidden="true"
                data-block={color}
                className="grid min-h-16 w-14 shrink-0 place-items-center md:w-16"
            >
                <Icon className="size-6" />
            </span>

            <div className="flex min-w-0 flex-1 items-baseline gap-4 self-center py-2.5">
                <div className="min-w-0 flex-1">
                    <p className="font-semibold text-pretty">{text}</p>
                    <p className="text-muted-foreground">
                        {toDeviceName(event)}
                    </p>

                    {canTakeBack && (
                        <p className="mt-1 max-w-prose text-pretty">
                            Not you? Open the email that we sent to your old
                            address, and take your account back. This works for
                            7 days after the change.
                        </p>
                    )}
                </div>

                <time
                    dateTime={event.createdAt}
                    className="shrink-0 text-muted-foreground tabular-nums"
                >
                    {new Date(event.createdAt).toLocaleTimeString("en-GB", {
                        timeStyle: "short",
                    })}
                </time>
            </div>
        </li>
    );
}
