import { MainHeading } from "@/components/main-heading";
import { CopyButton } from "@/components/ui/copy-button";
import { UserTile } from "@/components/user-tile";
import { textLink } from "@/features/account/form-parts";
import { toDayAndTime, toDayInSentence } from "@/lib/day-name";
import { EmailLink } from "../inbox/email-link";
import { Fact, Facts } from "../inbox/facts";
import { reasonNames } from "../reports/case-names";
import type { UserDetails } from "./queries";
import { userName, userStatusLooks } from "./user-names";

type UserFactsProps = {
    details: UserDetails;
    /** When the page arrived, in milliseconds. */
    now: number;
};

/** Who it is, and if the account works. */
export function UserFacts({
    details: { account, profile },
    now,
}: UserFactsProps) {
    const { user, oldUsernames, blockedAt, blockReason, lastLoginAt } = account;

    return (
        <div className="flex max-w-3xl flex-col gap-6">
            <div className="flex items-center gap-4">
                <UserTile
                    name={user.name}
                    photoUrl={profile.photoUrl}
                    className="size-20 rounded-xl text-4xl"
                />
                <MainHeading className="text-2xl wrap-anywhere md:text-3xl">
                    {userName(user)}
                </MainHeading>
            </div>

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

                <Fact name="Profile">
                    <ProfileFact
                        profile={profile}
                        username={user.username}
                        hasPhoto={account.hasPhoto}
                    />
                </Fact>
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

/** Everybody can see a public profile, so the admin can too. A private one stays private. */
function ProfileFact({
    profile: { isPublic, blockReason },
    username,
    hasPhoto,
}: {
    profile: UserDetails["profile"];
    username: string | null;
    hasPhoto: boolean;
}) {
    // This one is only for short links.
    if (blockReason && blockReason !== "DANGEROUS_WEBSITE") {
        return `You stopped it. Reason: ${reasonNames[blockReason]}`;
    }

    if (isPublic && username) {
        return (
            <>
                Public.{" "}
                <a
                    href={`/u/${username}`}
                    target="_blank"
                    rel="noreferrer"
                    className={textLink}
                >
                    Open it in a new tab
                </a>
            </>
        );
    }

    return hasPhoto
        ? "Private. The user has a photo, but only people who share with them can see it."
        : "Private";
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
