import Link from "next/link";
import { UserRoundXIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { addressOf, toItemKind } from "@/components/item-kinds";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { LoadingIndicator } from "@/components/ui/spinner";
import { UserTile } from "@/components/user-tile";
import { useAccount } from "@/features/account/session/login-watcher";
import { countOf } from "@/lib/count-of";
import { timeAgo } from "@/lib/time-ago";
import { inCollection } from "../describe-thing";
import { usePutBack } from "../mutations";
import { nameOfPerson, type PersonHere } from "../person-here";
import { type HistoryEntry, useHistory } from "./history";

const actions: Record<HistoryEntry["action"], string> = {
    ADDED: "added",
    CHANGED: "changed",
    TAKEN_OUT: "took out",
};

/** Who added, changed or took out something. */
export function HistoryList({ collectionId }: { collectionId: string }) {
    const history = useHistory(collectionId);

    if (history.isPending) {
        return <LoadingIndicator>Loading the history…</LoadingIndicator>;
    }

    if (history.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load the history"
                message={history.error.message}
                loading={history.isFetching}
                onTryAgain={() => history.refetch()}
            />
        );
    }

    const pages = history.data?.pages ?? [];
    const entries = pages.flatMap(({ items }) => items);

    if (entries.length === 0) {
        return (
            <p className="max-w-prose text-pretty text-muted-foreground">
                Nothing yet. As soon as somebody adds, changes or takes out
                something, you see it here.
            </p>
        );
    }

    return (
        <>
            <ul>
                {entries.map((entry) => (
                    <HistoryRow
                        key={entry.id}
                        collectionId={collectionId}
                        entry={entry}
                        now={history.dataUpdatedAt}
                    />
                ))}
            </ul>

            <ListEnd
                query={history}
                shown={`${countOf(entries.length, "change")} shown`}
                problem="We could not load the older changes"
                className="mt-5"
            >
                We keep who did it and when, but never the old words. After{" "}
                {pages[0].daysKept} days, a line is gone.
            </ListEnd>
        </>
    );
}

type HistoryRowProps = {
    collectionId: string;
    entry: HistoryEntry;
    now: number;
};

function HistoryRow({ collectionId, entry, now }: HistoryRowProps) {
    const { by, action, happenedAt, placeId, canPutBack } = entry;
    const putBack = usePutBack(collectionId);

    return (
        <li className="flex items-start gap-3 py-2.5">
            <PersonTile by={by} />

            <div className="min-w-0 flex-1 leading-snug">
                <p className="wrap-anywhere">
                    <span className="font-medium">{nameAtStart(by)}</span>{" "}
                    {actions[action]}{" "}
                    <ThingName entry={entry} collectionId={collectionId} />
                </p>
                <p className="text-sm text-muted-foreground tabular-nums">
                    <time dateTime={happenedAt}>
                        {timeAgo(happenedAt, now)}
                    </time>
                </p>
            </div>

            {canPutBack && placeId && (
                <Button
                    variant="outline"
                    size="sm"
                    loading={putBack.isPending}
                    onClick={() =>
                        putBack.mutate(placeId, { onError: showProblem })
                    }
                >
                    Put back
                </Button>
            )}
        </li>
    );
}

const nameAtStart = (by: PersonHere) => {
    const name = nameOfPerson(by);

    return by.person ? name : name.charAt(0).toUpperCase() + name.slice(1);
};

function PersonTile({ by }: { by: PersonHere }) {
    const me = useAccount();
    const person = by.isMe ? me : by.person;

    return person ? (
        <UserTile name={person.name} photoUrl={person.photoUrl} />
    ) : (
        <IconBox icon={UserRoundXIcon} tone="quiet" />
    );
}

type ThingNameProps = { entry: HistoryEntry; collectionId: string };

function ThingName({ entry, collectionId }: ThingNameProps) {
    const kind = toItemKind(entry.kind);

    if (!entry.exists) {
        return `a ${kind} that is deleted`;
    }

    if (!entry.name) {
        return `an empty ${kind}`;
    }

    // A bookmark has no page of its own.
    return kind === "bookmark" ? (
        <span dir="auto">“{entry.name}”</span>
    ) : (
        <Link
            href={inCollection(addressOf(kind, entry.thingId), collectionId)}
            dir="auto"
            className="text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
        >
            {entry.name}
        </Link>
    );
}
