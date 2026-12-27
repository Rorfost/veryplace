import {
    AtSignIcon,
    BanIcon,
    CircleDotIcon,
    KeyRoundIcon,
    LogInIcon,
    LogOutIcon,
    type LucideIcon,
    MailIcon,
    RotateCcwIcon,
    ShieldIcon,
    Trash2Icon,
} from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { toDeviceName } from "../device-name";
import type { SecurityEvent } from "../queries";

type Look = {
    text: string;
    icon: LucideIcon;
    tone?: "strong";
    /** Our team did it. So it was no device of the user. */
    byTeam?: boolean;
};

const LOGIN = { icon: LogInIcon };
const LOGOUT = { icon: LogOutIcon };

/** Someone who wants to take over the account needs one of these, so they stand out. */
const CHANGE = { tone: "strong" } as const;

const BY_TEAM = { ...CHANGE, byTeam: true };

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
        icon: KeyRoundIcon,
        text: "Changed the password",
    },
    PASSWORD_RESET: {
        ...CHANGE,
        icon: KeyRoundIcon,
        text: "Chose a new password with a link from an email",
    },
    EMAIL_CHANGE_REQUESTED: {
        ...CHANGE,
        icon: MailIcon,
        text: "Asked for a new email address",
    },
    EMAIL_CHANGED: {
        ...CHANGE,
        icon: MailIcon,
        text: "Changed the email address",
    },
    EMAIL_CHANGE_UNDONE: {
        ...CHANGE,
        icon: MailIcon,
        text: "Took the account back with the old email address",
    },
    GOOGLE_CONNECTED: {
        ...CHANGE,
        icon: LogInIcon,
        text: "Added the login with Google",
    },
    USERNAME_CHANGED: {
        ...CHANGE,
        icon: AtSignIcon,
        text: "Changed the username",
    },
    ACCOUNT_DELETED: {
        ...CHANGE,
        icon: Trash2Icon,
        text: "Deleted the account",
    },
    ACCOUNT_RESTORED: {
        ...CHANGE,
        icon: RotateCcwIcon,
        text: "Restored the account",
    },
    ADMIN_AREA_OPENED: {
        ...CHANGE,
        icon: ShieldIcon,
        text: "Opened the admin area",
    },
    DEVICE_LOGGED_OUT_BY_US: {
        ...BY_TEAM,
        icon: LogOutIcon,
        text: "Our team logged out one device",
    },
    ALL_DEVICES_LOGGED_OUT_BY_US: {
        ...BY_TEAM,
        icon: LogOutIcon,
        text: "Our team logged out all devices",
    },
    ACCOUNT_BLOCKED: {
        ...BY_TEAM,
        icon: BanIcon,
        text: "Our team blocked the account",
    },
    ACCOUNT_UNBLOCKED: {
        ...BY_TEAM,
        icon: RotateCcwIcon,
        text: "Our team ended the block",
    },
    USERNAME_REMOVED: {
        ...BY_TEAM,
        icon: AtSignIcon,
        text: "Our team removed the username",
    },
    ACCOUNT_DELETED_BY_US: {
        ...BY_TEAM,
        icon: Trash2Icon,
        text: "Our team deleted the account",
    },
    ACCOUNT_RESTORED_BY_US: {
        ...BY_TEAM,
        icon: RotateCcwIcon,
        text: "Our team restored the account",
    },
};

/** An open page can be older than the backend, and then it does not know the newest kinds. */
const UNKNOWN: Look = {
    ...CHANGE,
    icon: CircleDotIcon,
    text: "Changed something else",
};

const SEVEN_DAYS = 7 * 24 * 60 * 60 * 1000;

type SecurityEventRowProps = {
    event: SecurityEvent;
    /** When the list arrived, in milliseconds. */
    now: number;
};

export function SecurityEventRow({ event, now }: SecurityEventRowProps) {
    const { text, icon, tone, byTeam } = LOOKS[event.kind] ?? UNKNOWN;

    const canTakeBack =
        event.kind === "EMAIL_CHANGED" &&
        now - Date.parse(event.createdAt) < SEVEN_DAYS;

    return (
        <li className="flex gap-4">
            <IconBox icon={icon} tone={tone} className="mt-3" />

            <div className="flex min-w-0 flex-1 items-baseline gap-4 py-2.5">
                <div className="min-w-0 flex-1">
                    <p className="font-semibold text-pretty">{text}</p>
                    {!byTeam && (
                        <p className="text-muted-foreground">
                            {toDeviceName(event)}
                        </p>
                    )}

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
