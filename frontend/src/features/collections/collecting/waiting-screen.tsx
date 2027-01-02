"use client";

import { useState } from "react";
import { BackLink } from "@/components/back-link";
import { IconBox } from "@/components/icon-box";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { LoadingProblem } from "@/components/loading-problem";
import { MainHeading } from "@/components/main-heading";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { fileSize } from "@/lib/file-size";
import { withoutScheme } from "@/lib/short-address";
import { timeAgo } from "@/lib/time-ago";
import { useCollection } from "../queries";
import { useDecide, useWaitingThings, type WaitingThing } from "./queries";

/** What other people sent to a collection. The owner keeps it or deletes it, one by one or together. */
export function WaitingScreen({ collectionId }: { collectionId: string }) {
    const collection = useCollection(collectionId);
    const waiting = useWaitingThings(collectionId);

    return (
        <div className="@container max-w-5xl">
            <BackLink href={`/collections/${collectionId}`}>
                {collection.data?.name ?? "Collection"}
            </BackLink>

            <MainHeading className="text-3xl md:text-4xl">
                Waiting for you
            </MainHeading>
            <p className="mt-3 max-w-prose text-pretty text-muted-foreground">
                Other people sent these things. What you keep goes into your
                collection, and it is yours. What you do not decide is deleted
                after 30 days.
            </p>

            <div className="mt-6">
                {waiting.isPending && (
                    <LoadingIndicator>Loading what waits…</LoadingIndicator>
                )}

                {waiting.isLoadingError && (
                    <LoadingProblem
                        title="We could not load what waits"
                        message={waiting.error.message}
                        loading={waiting.isFetching}
                        onTryAgain={() => waiting.refetch()}
                    />
                )}

                {waiting.data?.length === 0 && (
                    <NoItemsYet text="Nothing waits for you now. New things from your link for adding come here first." />
                )}

                {waiting.data && waiting.data.length > 0 && (
                    <WaitingList
                        collectionId={collectionId}
                        things={waiting.data}
                        loadedAt={waiting.dataUpdatedAt}
                    />
                )}
            </div>
        </div>
    );
}

type WaitingListProps = {
    collectionId: string;
    things: WaitingThing[];
    loadedAt: number;
};

function WaitingList({ collectionId, things, loadedAt }: WaitingListProps) {
    const decide = useDecide(collectionId);
    const [chosen, setChosen] = useState<string[]>([]);

    // Something can be gone, because the sender took it back.
    const selected = things
        .map(({ id }) => id)
        .filter((id) => chosen.includes(id));
    const isAll = selected.length === things.length;
    const isWorking = (id: string) =>
        decide.isPending && decide.variables.ids.includes(id);

    async function run(ids: string[], keeps: boolean) {
        try {
            await decide.mutateAsync({ ids, keeps });
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        setChosen((chosen) => chosen.filter((id) => !ids.includes(id)));
        toast.add({
            type: "success",
            title: keeps
                ? `${countOf(ids.length, "thing")} added to your collection`
                : `${countOf(ids.length, "thing")} deleted`,
        });
    }

    return (
        <>
            <div className="flex min-h-12 flex-wrap items-center gap-x-4 gap-y-2 border-b pb-3">
                <label className="flex min-h-control cursor-pointer items-center gap-3">
                    <Checkbox
                        checked={isAll}
                        indeterminate={!isAll && selected.length > 0}
                        onCheckedChange={() =>
                            setChosen(isAll ? [] : things.map(({ id }) => id))
                        }
                    />
                    {selected.length > 0
                        ? `${selected.length} of ${things.length} chosen`
                        : "Choose all"}
                </label>

                {selected.length > 0 && (
                    <div className="ml-auto flex gap-2">
                        <Button
                            size="sm"
                            disabled={decide.isPending}
                            onClick={() => run(selected, true)}
                        >
                            Keep {selected.length}
                        </Button>
                        <Button
                            size="sm"
                            variant="outline"
                            disabled={decide.isPending}
                            onClick={() => run(selected, false)}
                        >
                            Delete {selected.length}
                        </Button>
                    </div>
                )}
            </div>

            <ul>
                {things.map((thing) => (
                    <WaitingRow
                        key={thing.id}
                        thing={thing}
                        now={loadedAt}
                        isChosen={chosen.includes(thing.id)}
                        isWorking={isWorking(thing.id)}
                        onChoose={(isChosen) =>
                            setChosen(
                                isChosen
                                    ? [...chosen, thing.id]
                                    : chosen.filter((id) => id !== thing.id),
                            )
                        }
                        onDecide={(keeps) => run([thing.id], keeps)}
                    />
                ))}
            </ul>
        </>
    );
}

type WaitingRowProps = {
    thing: WaitingThing;
    now: number;
    isChosen: boolean;
    isWorking: boolean;
    onChoose: (isChosen: boolean) => void;
    onDecide: (keeps: boolean) => void;
};

function WaitingRow({
    thing,
    now,
    isChosen,
    isWorking,
    onChoose,
    onDecide,
}: WaitingRowProps) {
    const { title, text, url, file, person, personName, addedAt } = thing;
    const kind = toItemKind(thing.kind);
    const name =
        title ??
        file?.name ??
        (url ? withoutScheme(url) : (text?.split("\n")[0] ?? `Empty ${kind}`));
    // Somebody without an account chose the name, so the owner sees that nobody checked it.
    const sender = person
        ? person.name
        : personName
          ? `${personName} (no account)`
          : "Somebody";

    return (
        <li className="flex items-start gap-3 border-b py-4 last:border-b-0">
            <span className="grid h-10 shrink-0 place-items-center">
                <Checkbox
                    aria-label={`Choose ${name}`}
                    checked={isChosen}
                    onCheckedChange={onChoose}
                />
            </span>
            <IconBox icon={itemIcons[kind]} className="max-sm:hidden" />

            <div className="min-w-0 flex-1">
                <p dir="auto" className="font-medium wrap-anywhere">
                    {name}
                </p>
                <p className="text-sm text-muted-foreground">
                    From {sender}, {timeAgo(addedAt, now)}
                    {file && `, ${fileSize(file.sizeBytes)}`}
                </p>

                {text && text !== name && (
                    <p
                        dir="auto"
                        className="mt-2 max-h-60 max-w-prose overflow-y-auto wrap-anywhere whitespace-pre-line"
                    >
                        {text}
                    </p>
                )}
                {url && (
                    <a
                        href={url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="mt-1 inline-flex min-h-control items-center rounded-sm wrap-anywhere text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
                    >
                        <span className="line-clamp-2">
                            {withoutScheme(url)}
                        </span>
                        <span className="sr-only"> (new tab)</span>
                    </a>
                )}
                {file && (
                    <a
                        href={`/api/v1/waiting-files/${file.id}/content`}
                        className="mt-1 inline-flex min-h-control items-center rounded-sm text-link underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring"
                    >
                        Download it to look at it
                    </a>
                )}

                <div className="mt-2 flex gap-2">
                    <Button
                        size="sm"
                        variant="secondary"
                        loading={isWorking}
                        aria-label={`Keep: ${name}`}
                        onClick={() => onDecide(true)}
                    >
                        Keep
                    </Button>
                    <Button
                        size="sm"
                        variant="ghost"
                        disabled={isWorking}
                        aria-label={`Delete: ${name}`}
                        onClick={() => onDecide(false)}
                    >
                        Delete
                    </Button>
                </div>
            </div>
        </li>
    );
}
