import {
    KeyRoundIcon,
    LockOpenIcon,
    MailCheckIcon,
    MailIcon,
    SendIcon,
    UserRoundIcon,
} from "lucide-react";
import type { FanLeaves } from "@/components/fan";

/*
 * The steps on the fan of the account pages. Each leaf is filled when its step is done. A leaf with
 * the name of a field stands out while the user is in that field.
 */

type NewAccount = {
    /** Not known when the user comes back with the link from the email. */
    name?: string;
    hasName: boolean;
    hasEmail: boolean;
    hasPassword: boolean;
    isConfirmed: boolean;
};

/** From the sign-up to the click on the link in the email. */
export function newAccountLeaves({
    name = "",
    hasName,
    hasEmail,
    hasPassword,
    isConfirmed,
}: NewAccount): FanLeaves {
    const [initial] = name.trim();

    return [
        {
            name: "name",
            thing: initial ? initial.toLocaleUpperCase() : <UserRoundIcon />,
            isFilled: hasName,
        },
        { name: "email", thing: <MailIcon />, isFilled: hasEmail },
        { name: "password", thing: <KeyRoundIcon />, isFilled: hasPassword },
        {
            name: "confirmation",
            thing: <MailCheckIcon />,
            isFilled: isConfirmed,
        },
    ];
}

type NewPassword = {
    hasEmail: boolean;
    hasLink: boolean;
    hasPassword: boolean;
    isSaved: boolean;
};

/** From a forgotten password to an account that opens again. */
export function newPasswordLeaves({
    hasEmail,
    hasLink,
    hasPassword,
    isSaved,
}: NewPassword): FanLeaves {
    return [
        { name: "email", thing: <MailIcon />, isFilled: hasEmail },
        { name: "link", thing: <SendIcon />, isFilled: hasLink },
        { name: "newPassword", thing: <KeyRoundIcon />, isFilled: hasPassword },
        { name: "open", thing: <LockOpenIcon />, isFilled: isSaved },
    ];
}
