import type { UserAction, UserDetails } from "./queries";

type ActionText = {
    /** The same words are on the button that opens the dialog and on the one that does it. */
    button: string;
    title: string;
    /** What happens to the user, and if the admin can undo it. */
    description: string;
    /** After it worked. */
    done: string;
    isDestructive?: boolean;
};

/** What the dialog says before an action. */
export function textOf(action: UserAction, { account }: UserDetails) {
    const isBlocked = account.blockedAt !== null;
    const isDeleted = account.deletedAt !== null;

    const texts: Record<UserAction, ActionText> = {
        LOG_OUT_DEVICE: {
            button: "Log out",
            title: "Log out this device?",
            description:
                "The user must log in again there. All other devices stay logged in.",
            done: "The device is logged out",
        },
        LOG_OUT_EVERYWHERE: {
            button: "Log out everywhere",
            title: "Log out all devices of this user?",
            description:
                "The user must log in again on every device. Nothing else changes.",
            done: "All devices are logged out",
        },
        SEND_PASSWORD_RESET: {
            button: "Send a password link",
            title: "Send a link for a new password?",
            description:
                "The user gets an email with a link to choose a new password. You never see the password, and the old one works until then.",
            done: "The link is on its way",
        },
        REMOVE_USERNAME: {
            button: "Take away a username",
            title: "Take away this username?",
            description:
                "Nobody can ever choose it again, and links with it stop at once. You cannot undo this. Without a username, the user must choose a new one at the next visit.",
            done: "The username is gone",
            isDestructive: true,
        },
        REMOVE_PHOTO: {
            button: "Take away the photo",
            title: "Take away the photo of this user?",
            description:
                "Nobody sees it anymore, also not on the public profile. The user gets an email and can choose another photo.",
            done: "The photo is gone",
            isDestructive: true,
        },
        SEND_CONFIRMATION: {
            button: "Send the confirmation again",
            title: "Send the email for the confirmation again?",
            description:
                "The user gets a new link to confirm the email. The link before stops working.",
            done: "The link is on its way",
        },
        STOP_PROFILE: {
            button: "Stop the public profile",
            title: "Stop the public profile?",
            description:
                "Nobody can open it anymore, and the user reads your reason on the page where they change it. The account and everything else keep working. You can allow it again.",
            done: "The profile is stopped",
            isDestructive: true,
        },
        ALLOW_PROFILE: {
            button: "Allow the public profile",
            title: "Allow the public profile again?",
            description:
                "Everybody can open it again, if the user still wants it to be public.",
            done: "The profile is allowed again",
        },
        CHANGE_STORAGE_LIMIT: {
            button: "Change the space",
            title: "How much space may this user have?",
            description:
                "For files, photos and pictures. With less space than the user needs now, nothing is deleted, but new files do not fit.",
            done: "The space is changed",
        },
        BLOCK: {
            button: "Block",
            title: "Block this user?",
            description:
                "All devices are logged out, and nobody can open what this user shared. The user gets an email with your reason. You can end the block at any time.",
            done: "The user is blocked",
            isDestructive: true,
        },
        UNBLOCK: {
            button: "End the block",
            title: "End the block?",
            description: isDeleted
                ? "The account stays deleted, but its owner can restore it again."
                : "The user can log in again, and everything that this user shared works like before. The user gets an email.",
            done: "The block is over",
        },
        DELETE: {
            button: "Delete the account",
            title: "Delete this account?",
            description: isBlocked
                ? "The user gets an email. In the next 30 days, only you can restore the account, because it is blocked. After that, it is gone for good."
                : "All devices are logged out, and nobody can open what this user shared. The user gets an email and can restore the account for 30 days. After that, it is gone for good.",
            done: "The account is deleted",
            isDestructive: true,
        },
        RESTORE: {
            button: "Restore the account",
            title: "Restore this account?",
            description: isBlocked
                ? "It is not deleted anymore, but it stays blocked."
                : "The user can log in again, and everything that this user shared works like before. The user gets an email.",
            done: "The account is back",
        },
        DELETE_FOR_GOOD: {
            button: "Delete for good now",
            title: "Delete this account for good?",
            description:
                "Everything in it is gone at once, also its files and links. The user cannot restore it anymore, and neither can you. Then anyone can use the email and the username again.",
            done: "The account is gone for good",
            isDestructive: true,
        },
    };

    return texts[action];
}
