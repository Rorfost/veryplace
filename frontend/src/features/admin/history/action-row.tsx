import Link from "next/link";
import {
    AtSignIcon,
    BanIcon,
    EyeIcon,
    FlagIcon,
    GlobeIcon,
    HardDriveIcon,
    KeyRoundIcon,
    ImageOffIcon,
    LinkIcon,
    LogOutIcon,
    MailIcon,
    MegaphoneIcon,
    PlayIcon,
    PowerIcon,
    RotateCcwIcon,
    Trash2Icon,
    UnlinkIcon,
} from "lucide-react";
import { textLink } from "@/features/account/form-parts";
import { toDayAndTime } from "@/lib/day-name";
import { reasonNames } from "../reports/case-names";
import { jobTextOf } from "../system/job-texts";
import { UserLink } from "../users/user-link";
import { userName } from "../users/user-names";
import { HistoryRow } from "./history-row";
import type { AdminAction } from "./queries";

/** The name of the user or of the job comes after the text. */
const looks = {
    USER_OPENED: { text: "Opened the page of", icon: EyeIcon },
    DEVICE_LOGGED_OUT: { text: "Logged out one device of", icon: LogOutIcon },
    ALL_DEVICES_LOGGED_OUT: {
        text: "Logged out all devices of",
        icon: LogOutIcon,
    },
    PASSWORD_RESET_SENT: {
        text: "Sent a link for a new password to",
        icon: KeyRoundIcon,
    },
    USER_BLOCKED: { text: "Blocked", icon: BanIcon },
    USER_UNBLOCKED: { text: "Ended the block of", icon: RotateCcwIcon },
    USERNAME_REMOVED: { text: "Took a username away from", icon: AtSignIcon },
    PHOTO_REMOVED: { text: "Took the photo away from", icon: ImageOffIcon },
    USER_DELETED: { text: "Deleted the account of", icon: Trash2Icon },
    USER_RESTORED: { text: "Restored the account of", icon: RotateCcwIcon },
    USER_DELETED_FOR_GOOD: {
        text: "Deleted an account for good",
        icon: Trash2Icon,
    },
    CONFIRMATION_SENT: {
        text: "Sent the confirmation again to",
        icon: MailIcon,
    },
    PROFILE_STOPPED: { text: "Stopped the public profile of", icon: BanIcon },
    PROFILE_ALLOWED: { text: "Allowed the public profile of", icon: GlobeIcon },
    STORAGE_LIMIT_CHANGED: {
        text: "Changed the space of",
        icon: HardDriveIcon,
    },
    SWITCHED_OFF: { text: "Turned off a part of VeryPlace", icon: PowerIcon },
    SWITCHED_ON: { text: "Turned on a part of VeryPlace", icon: PowerIcon },
    ANNOUNCEMENT_SHOWN: {
        text: "Showed a message to everybody",
        icon: MegaphoneIcon,
    },
    ANNOUNCEMENT_REMOVED: {
        text: "Removed the message to everybody",
        icon: MegaphoneIcon,
    },
    USERNAME_BANNED: { text: "Banned a username", icon: AtSignIcon },
    USERNAME_ALLOWED: { text: "Allowed a username again", icon: AtSignIcon },
    ITEM_TURNED_OFF: { text: "Turned off a link of", icon: UnlinkIcon },
    ITEM_TURNED_ON: { text: "Turned on a link of", icon: LinkIcon },
    REPORT_CLOSED: { text: "Closed a report about", icon: FlagIcon },
    JOB_STARTED: { text: "Started the background job", icon: PlayIcon },
    FAILED_EVENTS_TRIED: {
        text: "Tried the failed emails again",
        icon: MailIcon,
    },
} satisfies Record<AdminAction["kind"], unknown>;

/** The text says everything, so no name comes after it. */
const aboutNobody: AdminAction["kind"][] = [
    "FAILED_EVENTS_TRIED",
    "USER_DELETED_FOR_GOOD",
    "SWITCHED_OFF",
    "SWITCHED_ON",
    "ANNOUNCEMENT_SHOWN",
    "ANNOUNCEMENT_REMOVED",
    "USERNAME_BANNED",
    "USERNAME_ALLOWED",
];

type ActionProps = { action: AdminAction };

type ActionRowProps = ActionProps & {
    /** When the list arrived, in milliseconds. */
    now: number;
    /** On the page of one user, every row is about the same person. */
    isOnUserPage?: boolean;
};

/** One entry in the history of the admin. */
export function ActionRow({
    action,
    now,
    isOnUserPage = false,
}: ActionRowProps) {
    const { kind, admin, reason, username, note, reportCaseId } = action;
    const { text, icon } = looks[kind];

    const who = admin ? userName(admin) : "A removed account";

    return (
        <HistoryRow
            icon={icon}
            title={
                <>
                    {text}{" "}
                    {isOnUserPage ? "this user" : <Whom action={action} />}
                </>
            }
            footer={`${who}, ${toDayAndTime(action.createdAt, now)}`}
        >
            {username && (
                <p>
                    Username: <span translate="no">{username}</span>
                </p>
            )}
            {reason && <p>Reason: {reasonNames[reason]}</p>}
            {note && (
                <p dir="auto" className="whitespace-pre-line">
                    {note}
                </p>
            )}
            {reportCaseId && (
                <Link
                    href={`/admin/reports/${reportCaseId}`}
                    className={`w-fit ${textLink}`}
                >
                    Show the report
                </Link>
            )}
        </HistoryRow>
    );
}

/** Who or what the action was about. */
function Whom({ action: { kind, user, job, reportCaseId } }: ActionProps) {
    if (aboutNobody.includes(kind)) {
        return null;
    }

    if (job) {
        return `“${jobTextOf(job).title}”`;
    }

    if (user) {
        return <UserLink user={user} showsStatus={false} />;
    }

    // People can also share without an account. Everything else was about one.
    return reportCaseId
        ? "somebody without an account"
        : "somebody whose account is gone";
}
