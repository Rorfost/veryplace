"use client";

import { CircleMinusIcon, EllipsisIcon } from "lucide-react";
import { BackLink } from "@/components/back-link";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { RowLink } from "@/components/row-link";
import { showProblem } from "@/components/show-problem";
import { TabsHeading } from "@/components/tabs-heading";
import { Button } from "@/components/ui/button";
import { ButtonLink } from "@/components/ui/button-link";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { LoadingIndicator } from "@/components/ui/spinner";
import { UserTile } from "@/components/user-tile";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { useRemoveFollower } from "../mutations";
import { type FollowPerson, type PeopleList, usePeople } from "../queries";
import { FollowPersonButton } from "./follow-person-button";

const tabs = [
    { address: "/profile/followers", name: "Followers" },
    { address: "/profile/following", name: "Following" },
];

const nobodyYet: Record<PeopleList, string> = {
    followers:
        "Nobody follows you yet. People can do it on your public profile.",
    following:
        "You follow nobody yet. Open the profile of somebody on Discover and choose “Follow”.",
};

/** Only the user sees these names. Everybody else sees the numbers. */
export function PeopleScreen({ list }: { list: PeopleList }) {
    return (
        <div className="@container max-w-2xl">
            <BackLink href="/profile">Profile</BackLink>
            <TabsHeading title="People" label="Who follows whom" tabs={tabs} />
            <People list={list} />
        </div>
    );
}

function People({ list }: { list: PeopleList }) {
    const found = usePeople(list);
    const people = found.data?.pages.flatMap((page) => page.people) ?? [];

    if (found.isPending) {
        return <LoadingIndicator>Loading people…</LoadingIndicator>;
    }

    if (found.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load people"
                message={found.error.message}
                loading={found.isFetching}
                onTryAgain={() => found.refetch()}
            />
        );
    }

    if (people.length === 0 && !found.hasNextPage) {
        return (
            <NoItemsYet
                text={nobodyYet[list]}
                action={
                    <ButtonLink href="/discover" variant="outline">
                        Open Discover
                    </ButtonLink>
                }
            />
        );
    }

    return (
        <>
            <ul>
                {people.map((person) => (
                    <PersonRow
                        key={person.id}
                        person={person}
                        isFollower={list === "followers"}
                    />
                ))}
            </ul>

            <ListEnd
                className="mt-4"
                query={found}
                shown={`${countOf(people.length, "person", "people")} shown`}
                problem="We could not load more"
                more="Show more"
            >
                {null}
            </ListEnd>
        </>
    );
}

type PersonRowProps = { person: FollowPerson; isFollower: boolean };

function PersonRow({ person, isFollower }: PersonRowProps) {
    const { name, username, photoUrl, hasProfile, isFollowed } = person;

    return (
        <li className="relative -mx-3 flex min-h-16 items-center gap-3 rounded-lg px-3 py-2.5 transition-colors duration-150 hover:bg-muted/60 motion-reduce:transition-none">
            <UserTile
                name={name}
                photoUrl={photoUrl}
                className="size-11 text-lg"
            />

            <div className="min-w-0 flex-1 leading-snug">
                {hasProfile && username ? (
                    <RowLink href={`/u/${username}`}>{name}</RowLink>
                ) : (
                    <p className="font-semibold wrap-anywhere">{name}</p>
                )}
                {username && (
                    <p className="truncate text-muted-foreground">
                        @{username}
                    </p>
                )}
            </div>

            <div className="relative z-10 flex shrink-0 items-center gap-1">
                {username && (hasProfile || isFollowed) && (
                    <FollowPersonButton
                        size="sm"
                        person={{ username, name }}
                        isFollowed={isFollowed}
                    />
                )}
                {isFollower && <FollowerMenu person={person} />}
            </div>
        </li>
    );
}

function FollowerMenu({ person: { id, name } }: { person: FollowPerson }) {
    const remove = useRemoveFollower();

    return (
        <Menu>
            <MenuTrigger
                aria-label={`More for ${name}`}
                title="More"
                render={
                    <Button
                        variant="ghost"
                        size="icon"
                        className="text-muted-foreground"
                    />
                }
            >
                <EllipsisIcon aria-hidden="true" />
            </MenuTrigger>

            <MenuContent align="end">
                <MenuItem
                    disabled={remove.isPending}
                    onClick={() => remove.mutate(id, { onError: showProblem })}
                >
                    <CircleMinusIcon aria-hidden="true" />
                    Remove follower
                </MenuItem>
            </MenuContent>
        </Menu>
    );
}
