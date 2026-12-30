import {
    AtSignIcon,
    BanIcon,
    CircleDotIcon,
    DownloadIcon,
    ImageOffIcon,
    KeyRoundIcon,
    LogInIcon,
    LogOutIcon,
    type LucideIcon,
    MailIcon,
    RotateCcwIcon,
    ShieldIcon,
    Trash2Icon,
    UsersIcon,
} from "lucide-react";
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
    DATA_DOWNLOADED: {
        ...CHANGE,
        icon: DownloadIcon,
        text: "Downloaded all data",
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
    ACCESS_GIVEN: { icon: UsersIcon, text: "Gave somebody access" },
    ACCESS_CHANGED: {
        icon: UsersIcon,
        text: "Changed what somebody can do",
    },
    ACCESS_TAKEN_AWAY: { icon: UsersIcon, text: "Took access away" },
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
    PHOTO_REMOVED: {
        ...BY_TEAM,
        icon: ImageOffIcon,
        text: "Our team removed the photo",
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

/** The words and the icon of one entry. */
export const lookOf = ({ kind }: SecurityEvent) => LOOKS[kind] ?? UNKNOWN;
