"use client";

import { useState } from "react";
import { BanIcon, CircleMinusIcon, EllipsisIcon, FlagIcon } from "lucide-react";
import { addressOf, itemIcons, toItemKind } from "@/components/item-kinds";
import { ListEnd } from "@/components/list-end";
import { ListRow } from "@/components/list-row";
import { LoadingProblem } from "@/components/loading-problem";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { useAccount } from "@/features/account/session/login-watcher";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { ReportDialog } from "@/features/sharing/report/report-dialog";
import {
    type ReportedThing,
    useReport,
} from "@/features/sharing/report/use-report";
import { countOf } from "@/lib/count-of";
import { toDayName } from "@/lib/day-name";
import { useThingsOfOthers } from "../mutations";
import { nameOfRight } from "../people/right-menu";
import { type ThingOfSomebody, useSharedWithMe } from "../queries";
import { BlockedPeople } from "./blocked-people";
import { SharedHeading } from "./shared-heading";

/** Everything that other people gave to the user. */
export function SharedWithMeScreen() {
    return (
        <div className="@container max-w-3xl">
            <SharedHeading />
            <SharedThings />
            <BlockedPeople />
        </div>
    );
}

function SharedThings() {
    const { email, username } = useAccount();
    const shared = useSharedWithMe();

    if (shared.isPending) {
        return <LoadingIndicator>Loading what is shared…</LoadingIndicator>;
    }

    if (shared.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load what is shared with you"
                message={shared.error.message}
                loading={shared.isFetching}
                onTryAgain={() => shared.refetch()}
            />
        );
    }

    const items = shared.data?.pages.flatMap((page) => page.items) ?? [];

    if (items.length === 0 && !shared.hasNextPage) {
        return (
            <NoItemsYet
                text={`Nobody shares something with you yet. Give people your ${username ? `username @${username} or your ` : ""}email ${email}, so they can add you.`}
            />
        );
    }

    return (
        <>
            <ul>
                {items.map((item) => (
                    <SharedThingRow
                        key={item.id}
                        item={item}
                        now={shared.dataUpdatedAt}
                    />
                ))}
            </ul>

            <ListEnd
                className="mt-4"
                query={shared}
                shown={`${countOf(items.length, "thing")} shown`}
                problem="We could not load more"
            >
                {!shared.hasNextPage && countOf(items.length, "thing")}
            </ListEnd>
        </>
    );
}

type SharedThingRowProps = {
    item: ThingOfSomebody;
    /** When the list arrived, in milliseconds. */
    now: number;
};

function SharedThingRow({ item, now }: SharedThingRowProps) {
    const { itemId, owner, right, isNew, sharedAt } = item;
    const kind = toItemKind(item.kind);
    const name = item.name || `Empty ${kind}`;

    return (
        <ListRow
            icon={itemIcons[kind]}
            href={addressOf(kind, itemId)}
            name={name}
            mark={isNew ? "New" : undefined}
            action={<SharedThingActions item={item} name={name} />}
        >
            <span className="wrap-anywhere">
                {owner.name}
                {owner.username && ` (@${owner.username})`}
            </span>
            <span>{nameOfRight(right)}</span>
            <time dateTime={sharedAt}>{toDayName(sharedAt, now)}</time>
        </ListRow>
    );
}

type SharedThingActionsProps = { item: ThingOfSomebody; name: string };

function SharedThingActions({
    item: { id: sharedId, owner, kind, itemId },
    name,
}: SharedThingActionsProps) {
    const [isReporting, setIsReporting] = useState(false);
    // The other kinds come only inside a collection, so they are never in this list.
    const report = useReport({ kind: kind as ReportedThing["kind"], itemId });
    const { remove, bringBack, blockOwner } = useThingsOfOthers();
    const ownerName = owner.username ? `@${owner.username}` : owner.name;

    const removeFromList = () =>
        remove.mutate(sharedId, {
            onSuccess: () =>
                toast.add({
                    type: "success",
                    title: "Removed from your list",
                    description: `“${name}” still belongs to ${owner.name}.`,
                    actionProps: {
                        children: "Undo",
                        onClick: () =>
                            bringBack.mutateAsync(sharedId).catch(showProblem),
                    },
                }),
            onError: showProblem,
        });

    const block = () =>
        blockOwner.mutate(sharedId, {
            onSuccess: () =>
                toast.add({
                    type: "success",
                    title: `${ownerName} is blocked`,
                    description:
                        "Nothing from this person reaches you anymore. You can change it below the list.",
                }),
            onError: showProblem,
        });

    return (
        <>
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
                        onClick={removeFromList}
                        disabled={remove.isPending}
                    >
                        <CircleMinusIcon aria-hidden="true" />
                        Remove from my list
                    </MenuItem>
                    <MenuItem onClick={block} disabled={blockOwner.isPending}>
                        <BanIcon aria-hidden="true" />
                        Block {ownerName}
                    </MenuItem>
                    <MenuItem onClick={() => setIsReporting(true)}>
                        <FlagIcon aria-hidden="true" />
                        Report
                    </MenuItem>
                </MenuContent>
            </Menu>

            <ReportDialog
                report={report}
                isOpen={isReporting}
                onOpenChange={setIsReporting}
            />
        </>
    );
}
