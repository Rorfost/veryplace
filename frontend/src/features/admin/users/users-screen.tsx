"use client";

import { useState } from "react";
import { ArrowUpDownIcon } from "lucide-react";
import { FilterMenu } from "@/components/filter-menu";
import { ItemRow } from "@/components/item-row";
import { LoadingProblem } from "@/components/loading-problem";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { SearchInput } from "@/components/ui/search-input";
import { LoadingIndicator } from "@/components/ui/spinner";
import { UserTile } from "@/components/user-tile";
import { countOf } from "@/lib/count-of";
import { fileSize } from "@/lib/file-size";
import { timeAgo } from "@/lib/time-ago";
import { useSettled } from "@/lib/use-settled";
import { InboxList } from "../inbox/inbox-list";
import {
    type TopUsersBy,
    type UserFilter,
    type UserRow,
    useTopUsers,
    useUsers,
} from "./queries";
import {
    describeUser,
    isStopped,
    userName,
    userStatusLooks,
} from "./user-names";
import { UsersHeading } from "./users-heading";

const orders = [
    { value: "SPACE", name: "Most space" },
    { value: "OPENS", name: "Most opens" },
] as const;

const statuses = [
    { value: "ALL", label: "All" },
    { value: "ACTIVE", label: userStatusLooks.ACTIVE.name },
    { value: "WAITING", label: userStatusLooks.WAITING.name },
    { value: "BLOCKED", label: userStatusLooks.BLOCKED.name },
    { value: "DELETED", label: userStatusLooks.DELETED.name },
] as const;

const WAIT_AFTER_LAST_LETTER = 300;

/** Everybody with an account. */
export function UsersScreen() {
    // Without a choice, the newest users come first.
    const [order, setOrder] = useState<TopUsersBy>();

    const orderMenu = (
        <FilterMenu
            icon={ArrowUpDownIcon}
            title="Newest"
            label="Order"
            all="Newest"
            options={orders}
            chosen={order}
            onChoose={setOrder}
        />
    );

    return (
        <>
            <UsersHeading />

            <section
                aria-label="All users"
                className="flex max-w-5xl flex-col gap-4"
            >
                {order ? (
                    <TopUsers by={order}>{orderMenu}</TopUsers>
                ) : (
                    <NewestUsers>{orderMenu}</NewestUsers>
                )}
            </section>
        </>
    );
}

/** @param children the menu to sort, at the end of the filters */
function NewestUsers({ children }: { children: React.ReactNode }) {
    const [typed, setTyped] = useState("");
    const [status, setStatus] = useState<UserFilter["status"]>("ALL");

    const search = useSettled(typed.trim(), WAIT_AFTER_LAST_LETTER);
    const users = useUsers({ status, search });

    return (
        <>
            <SearchInput
                label="Search by username, name, email or account ID"
                placeholder="Username, name, email or account ID"
                value={typed}
                onChange={({ target }) => setTyped(target.value)}
            />

            <div className="flex flex-wrap items-center justify-between gap-2">
                <ChoiceGroup
                    look="quiet"
                    aria-label="Which users"
                    options={statuses}
                    value={status}
                    onValueChange={setStatus}
                />
                {children}
            </div>

            <InboxList
                query={users}
                thing="user"
                emptyText="No user fits your search."
            >
                {(row, now) => (
                    <UserItem
                        key={row.user.id}
                        row={row}
                        side={[
                            `Joined ${timeAgo(row.user.signedUpAt, now)}`,
                            countOf(row.sharedItems, "shared thing"),
                        ]}
                    />
                )}
            </InboxList>
        </>
    );
}

const topLists: Record<
    TopUsersBy,
    { help: string; sideOf: (row: UserRow) => [string, string] }
> = {
    SPACE: {
        help: "The 50 users whose files need the most space, together with the trash.",
        sideOf: ({ usedBytes, files }) => [
            fileSize(usedBytes),
            countOf(files, "file"),
        ],
    },
    OPENS: {
        help: "The 50 users whose shared things people open the most.",
        sideOf: ({ opens, sharedItems }) => [
            countOf(opens, "open"),
            countOf(sharedItems, "shared thing"),
        ],
    },
};

type TopUsersProps = {
    by: TopUsersBy;
    /** The menu to sort. */
    children: React.ReactNode;
};

function TopUsers({ by, children }: TopUsersProps) {
    return (
        <>
            <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-pretty text-muted-foreground">
                    {topLists[by].help}
                </p>
                {children}
            </div>
            <TopUserList by={by} />
        </>
    );
}

function TopUserList({ by }: { by: TopUsersBy }) {
    const users = useTopUsers(by);

    if (users.isPending) {
        return <LoadingIndicator>Loading the users…</LoadingIndicator>;
    }

    if (users.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load the users"
                message={users.error.message}
                loading={users.isFetching}
                onTryAgain={() => users.refetch()}
            />
        );
    }

    return users.data?.length === 0 ? (
        <p role="status">Nobody is on this list yet.</p>
    ) : (
        <ol>
            {users.data?.map((row) => (
                <UserItem
                    key={row.user.id}
                    row={row}
                    side={topLists[by].sideOf(row)}
                />
            ))}
        </ol>
    );
}

function UserItem({ row, side }: { row: UserRow; side: [string, string] }) {
    const { user, profile } = row;

    return (
        <ItemRow
            icon={userStatusLooks[user.status].icon}
            // Only a public profile has a photo here.
            picture={
                profile.photoUrl && (
                    <UserTile name={user.name} photoUrl={profile.photoUrl} />
                )
            }
            mark={profile.isPublic ? "Public" : undefined}
            isQuiet={isStopped(user)}
            href={`/admin/users/${user.id}`}
            title={userName(user)}
            details={describeUser(user)}
            side={side}
        />
    );
}
