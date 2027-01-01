"use client";

import Link from "next/link";
import { ListEnd } from "@/components/list-end";
import { ButtonLink } from "@/components/ui/button-link";
import { FollowPersonButton } from "@/features/community/people/follow-person-button";
import {
    type PersonNumbers,
    usePersonNumbers,
    usePublicCollections,
} from "@/features/community/queries";
import { ReportButton } from "@/features/sharing/report/report-button";
import { useWantedTap } from "@/features/wanted-tap/use-wanted-tap";
import { ProfileView } from "../profile-view";
import type { PublicProfile } from "../queries";
import { ShareProfileButton } from "./share-profile-button";

type PublicProfileScreenProps = {
    profile: PublicProfile;
    isLoggedIn: boolean;
};

/** The page that everybody can open at /u/username. */
export function PublicProfileScreen({
    profile,
    isLoggedIn,
}: PublicProfileScreenProps) {
    const { username, name } = profile;
    const numbers = usePersonNumbers(username).data;
    const collections = usePublicCollections({
        tab: "NEWEST",
        author: username,
    });
    const published =
        collections.data?.pages.flatMap((page) => page.collections) ?? [];
    const isMe = numbers?.isMe ?? false;

    useWantedTap(isLoggedIn);

    return (
        <div className="flex w-full max-w-5xl flex-1 flex-col">
            <ProfileView
                profile={profile}
                isLoggedIn={isLoggedIn}
                published={published}
                numbers={<Numbers numbers={numbers} />}
                actions={
                    <>
                        {isMe ? (
                            <ButtonLink href="/profile/public">
                                Edit profile
                            </ButtonLink>
                        ) : (
                            <FollowPersonButton
                                person={{ username, name }}
                                isFollowed={numbers?.isFollowed ?? false}
                                isLoggedIn={isLoggedIn}
                                disabled={!numbers}
                            />
                        )}
                        <ShareProfileButton name={name} />
                    </>
                }
            />

            {collections.hasNextPage && (
                <ListEnd
                    className="mt-8"
                    query={collections}
                    shown=""
                    problem="We could not load more"
                    more="Show more"
                >
                    {null}
                </ListEnd>
            )}

            {!isMe && (
                <footer className="mt-auto flex flex-wrap items-center justify-between gap-x-6 pt-16 text-muted-foreground">
                    <p className="max-w-prose text-pretty">
                        VeryPlace did not check who @{username} is.
                    </p>
                    <ReportButton what="profile" className="-mx-2.5" />
                </footer>
            )}
        </div>
    );
}

/** The names of the people are only for the user. Everybody else sees how many there are. */
function Numbers({ numbers }: { numbers: PersonNumbers | undefined }) {
    const followers = (
        <Count
            count={numbers?.followers}
            name={numbers?.followers === 1 ? "follower" : "followers"}
        />
    );
    const following = <Count count={numbers?.following} name="following" />;

    return (
        <ul className="flex flex-wrap gap-x-6 gap-y-1 @2xl:gap-x-8">
            <li>
                <Count
                    count={numbers?.collections}
                    name={
                        numbers?.collections === 1
                            ? "public collection"
                            : "public collections"
                    }
                />
            </li>
            <li>
                {numbers?.isMe ? (
                    <NumberLink href="/profile/followers">
                        {followers}
                    </NumberLink>
                ) : (
                    followers
                )}
            </li>
            <li>
                {numbers?.isMe ? (
                    <NumberLink href="/profile/following">
                        {following}
                    </NumberLink>
                ) : (
                    following
                )}
            </li>
        </ul>
    );
}

/** The space is there before the number, so the page does not jump. */
const Count = ({
    count,
    name,
}: {
    count: number | undefined;
    name: string;
}) => (
    <>
        <span className="inline-block min-w-[1ch] font-semibold tabular-nums">
            {count?.toLocaleString("en")}
        </span>{" "}
        {name}
    </>
);

const NumberLink = (props: React.ComponentProps<typeof Link>) => (
    <Link
        {...props}
        className="rounded-sm underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
    />
);
