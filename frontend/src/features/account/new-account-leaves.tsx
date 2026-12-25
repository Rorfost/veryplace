import { KeyRoundIcon, MailIcon, UserRoundIcon } from "lucide-react";
import type { FanLeaf } from "@/components/fan";

type NewAccount = {
    name?: string;
    hasEmail: boolean;
    hasPassword: boolean;
};

/** A new account starts with three empty leaves. Each one is filled when that part is done. */
export function newAccountLeaves({
    name = "",
    hasEmail,
    hasPassword,
}: NewAccount): FanLeaf[] {
    const [initial] = name.trim();

    return [
        {
            name: "person",
            thing: initial ? initial.toLocaleUpperCase() : <UserRoundIcon />,
            isFilled: name.trim() !== "",
        },
        { name: "email", thing: <MailIcon />, isFilled: hasEmail },
        { name: "password", thing: <KeyRoundIcon />, isFilled: hasPassword },
    ];
}
