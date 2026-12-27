import Link from "next/link";
import { textLink } from "@/features/account/form-parts";
import type { User } from "./queries";
import { isStopped, userName, userStatusLooks } from "./user-names";

type UserLinkProps = {
    user: User;
    /** False in a text about the past, because the status is the one of today. */
    showsStatus?: boolean;
};

/** The name of a user inside a text. It opens the page of this user. */
export function UserLink({ user, showsStatus = true }: UserLinkProps) {
    return (
        <>
            <Link href={`/admin/users/${user.id}`} className={textLink}>
                {userName(user)}
            </Link>
            {showsStatus &&
                isStopped(user) &&
                ` (${userStatusLooks[user.status].name.toLowerCase()})`}
        </>
    );
}
