import {
    BanIcon,
    HourglassIcon,
    Trash2Icon,
    UserRoundIcon,
} from "lucide-react";
import type { User, UserStatus } from "./queries";

export const userStatusLooks = {
    ACTIVE: { name: "Active", icon: UserRoundIcon },
    WAITING: { name: "Email not confirmed", icon: HourglassIcon },
    BLOCKED: { name: "Blocked", icon: BanIcon },
    DELETED: { name: "Deleted", icon: Trash2Icon },
} satisfies Record<UserStatus, unknown>;

/** Nobody can use the account now. */
export const isStopped = ({ status }: User) =>
    status === "BLOCKED" || status === "DELETED";

/** The username is only missing for a short time after the sign-up. */
export const userName = ({ username, name }: User) => username ?? name;

/** One line below the name, such as "Blocked, Asha Rao, asha@example.com". */
export function describeUser({ status, username, name, email }: User) {
    return [
        status !== "ACTIVE" && userStatusLooks[status].name,
        username !== null && name,
        email,
    ]
        .filter(Boolean)
        .join(", ");
}
