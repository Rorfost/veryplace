import { MainHeading } from "@/components/main-heading";
import { CopyButton } from "@/components/ui/copy-button";
import { toDayAndTime, toDayInSentence } from "@/lib/day-name";
import { EmailLink } from "../inbox/email-link";
import { Fact, Facts } from "../inbox/facts";
import { reasonNames } from "../reports/case-names";
import type { UserDetails } from "./queries";
import { userName, userStatusLooks } from "./user-names";

type UserFactsProps = {
    account: UserDetails["account"];
    /** When the page arrived, in milliseconds. */
    now: number;
};

/** Who it is, and if the account works. */
export function UserFacts({ account, now }: UserFactsProps) {
    const { user, oldUsernames, blockedAt, blockReason, lastLoginAt } = account;

    return (
        <div className="flex max-w-3xl flex-col gap-6">
            <MainHeading className="text-2xl wrap-anywhere md:text-3xl">
                {userName(user)}
            </MainHeading>

            <Facts>
                <Fact name="Status">{userStatusLooks[user.status].name}</Fact>

                {blockedAt && blockReason && (
                    <Fact name="Blocked">
                        {toDayAndTime(blockedAt, now)}. Reason:{" "}
                        {reasonNames[blockReason]}
                    </Fact>
                )}

                {account.deletedAt && account.restorableUntil && (
                    <Fact name="Deleted">
                        {describeDeletion(
                            account.deletedAt,
                            account.restorableUntil,
                            now,
                        )}
                    </Fact>
                )}

                <Fact name="Name">{user.name}</Fact>
                <Fact name="Username">{user.username ?? "Not chosen yet"}</Fact>

                {oldUsernames.length > 0 && (
                    <Fact name="Old usernames">{oldUsernames.join(", ")}</Fact>
                )}

                <Fact name="Email">
                    <EmailLink
                        email={user.email}
                        subject="Your VeryPlace account"
                    />
                </Fact>
                <Fact name="Logs in with">{describeLogin(account)}</Fact>
                <Fact name="Joined">{toDayAndTime(user.signedUpAt, now)}</Fact>
                <Fact name="Last login">
                    {lastLoginAt
                        ? toDayAndTime(lastLoginAt, now)
                        : "Not in the last 90 days"}
                </Fact>
                <Fact name="Account ID">
                    <span translate="no">{user.id}</span>
                </Fact>
            </Facts>

            <CopyButton
                variant="outline"
                className="w-fit"
                text={user.id}
                label="Copy the ID"
            />
        </div>
    );
}

function describeDeletion(
    deletedAt: string,
    restorableUntil: string,
    now: number,
) {
    const end = toDayInSentence(restorableUntil, now);

    return Date.parse(restorableUntil) > now
        ? `${toDayAndTime(deletedAt, now)}. Gone for good after ${end}`
        : `${toDayAndTime(deletedAt, now)}. We remove it soon`;
}

function describeLogin({
    hasPassword,
    hasGoogleLogin,
}: UserDetails["account"]) {
    if (hasPassword && hasGoogleLogin) {
        return "Password or Google";
    }

    return hasGoogleLogin ? "Google" : "Password";
}
