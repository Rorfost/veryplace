import { useState } from "react";
import { cn } from "cn";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { SearchInput } from "@/components/ui/search-input";
import { LoadingIndicator } from "@/components/ui/spinner";
import { isMine } from "@/features/access/own-thing";
import { canBeInCollection, useSearch } from "@/features/search/queries";
import { countOf } from "@/lib/count-of";
import { useSettled } from "@/lib/use-settled";
import { useAddThings } from "./mutations";
import type { Collection, ThingKind, ThingReference } from "./queries";
import { AddToCollectionDialog } from "./add-to-collection-dialog";

const WAIT_AFTER_LAST_LETTER = 250;

/** The same limit as in the backend, for one request. */
const MAX_AT_ONCE = 100;

/** Everything else has an address that belongs to one person, so there is no copy of it. */
const WITH_COPIES: ThingKind[] = ["NOTE", "TASK", "BOOKMARK", "FILE"];

type DialogProps = {
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
};

/** Finds things that the user already has, and puts them into this collection. */
export function ExistingThingsDialog({
    collection,
    isOpen,
    onOpenChange,
}: DialogProps & { collection: Collection }) {
    const add = useAddThings();
    const isOwner = isMine(collection.access);

    async function addAll(things: ThingReference[]) {
        try {
            await add.mutateAsync({ collectionId: collection.id, things });
            onOpenChange(false);
        } catch (error) {
            showProblem(error as Error);
        }
    }

    return (
        <Dialog open={isOpen} onOpenChange={onOpenChange}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>Add something that you have</DialogTitle>
                    {!isOwner && (
                        <DialogDescription>
                            A copy goes into this collection, and it belongs to{" "}
                            {collection.access.owner?.name}. Yours stays as it
                            is, and only you see it.
                        </DialogDescription>
                    )}
                </DialogHeader>

                <ThingChoice
                    onlyKinds={isOwner ? undefined : WITH_COPIES}
                    old={collection.things}
                    isWorking={add.isPending}
                    onChoose={addAll}
                />
            </DialogContent>
        </Dialog>
    );
}

type SeveralToCollectionProps = {
    /** What the page shows. */
    kind: ThingKind;
    className?: string;
};

/** On a list: chooses several things, and then the collection for them. */
export function SeveralToCollection({
    kind,
    className,
}: SeveralToCollectionProps) {
    const [isOpen, setIsOpen] = useState(false);
    const [things, setThings] = useState<ThingReference[]>([]);
    const [isAdding, setIsAdding] = useState(false);
    const Icon = itemIcons.collection;

    return (
        <>
            <Button
                variant="ghost"
                size="sm"
                onClick={() => setIsOpen(true)}
                className={cn(
                    "mb-2 -ml-2.5 self-start text-muted-foreground",
                    className,
                )}
            >
                <Icon aria-hidden="true" />
                Add to collection
            </Button>

            <Dialog open={isOpen} onOpenChange={setIsOpen}>
                <DialogContent className="max-w-lg">
                    <DialogHeader>
                        <DialogTitle>
                            Which {toItemKind(kind)}s belong together?
                        </DialogTitle>
                    </DialogHeader>

                    <ThingChoice
                        kind={kind}
                        onChoose={(things) => {
                            setThings(things);
                            setIsOpen(false);
                            setIsAdding(true);
                        }}
                    />
                </DialogContent>
            </Dialog>

            <AddToCollectionDialog
                things={things}
                isOpen={isAdding}
                onOpenChange={setIsAdding}
            />
        </>
    );
}

type ThingChoiceProps = {
    /** Only things of this kind. */
    kind?: ThingKind;
    /** Leaves out everything that cannot go there. */
    onlyKinds?: ThingKind[];
    /** What is already there, so nobody chooses it again. */
    old?: ThingReference[];
    isWorking?: boolean;
    onChoose: (things: ThingReference[]) => void;
};

/** Without words, it shows the newest things. The chosen ones stay chosen after another search. */
function ThingChoice({
    kind,
    onlyKinds,
    old = [],
    isWorking = false,
    onChoose,
}: ThingChoiceProps) {
    const [typed, setTyped] = useState("");
    const words = useSettled(typed.trim(), WAIT_AFTER_LAST_LETTER);
    const results = useSearch(words, { kind }, { showsNewest: true });
    const [chosen, setChosen] = useState<ThingReference[]>([]);

    const items = (results.data?.pages.flatMap((page) => page.items) ?? [])
        .filter(canBeInCollection)
        .filter(({ kind }) => !onlyKinds || onlyKinds.includes(kind));

    const has = (things: ThingReference[], { id }: ThingReference) =>
        things.some((thing) => thing.id === id);

    const change = ({ kind, id }: ThingReference, isChosen: boolean) =>
        setChosen((things) =>
            isChosen
                ? [...things, { kind, id }]
                : things.filter((thing) => thing.id !== id),
        );

    return (
        <>
            <div className="flex min-h-0 flex-col gap-3">
                <SearchInput
                    label="Find your things"
                    placeholder="Search"
                    maxLength={100}
                    value={typed}
                    onChange={({ target }) => setTyped(target.value)}
                />

                {results.isPending && (
                    <LoadingIndicator>Loading…</LoadingIndicator>
                )}
                {results.isLoadingError && (
                    <p role="alert">{results.error.message}</p>
                )}
                {results.data && items.length === 0 && (
                    <p role="status" className="text-muted-foreground">
                        {words
                            ? `Nothing found for “${words}”.`
                            : "You have nothing here yet."}
                    </p>
                )}

                <ul className="-mx-3 max-h-80 overflow-y-auto overscroll-contain">
                    {items.map((item) => {
                        const Icon = itemIcons[toItemKind(item.kind)];
                        const isOld = has(old, item);

                        return (
                            <li key={item.id}>
                                <label className="flex min-h-control cursor-pointer items-center gap-3 rounded-lg px-3 py-2 hover:bg-accent has-data-disabled:cursor-not-allowed">
                                    <Checkbox
                                        checked={isOld || has(chosen, item)}
                                        disabled={
                                            isOld ||
                                            (chosen.length >= MAX_AT_ONCE &&
                                                !has(chosen, item))
                                        }
                                        onCheckedChange={(isChosen) =>
                                            change(item, isChosen)
                                        }
                                    />
                                    <Icon
                                        aria-hidden="true"
                                        className="size-5 shrink-0 text-muted-foreground"
                                    />
                                    <span
                                        dir="auto"
                                        className="min-w-0 truncate font-medium"
                                    >
                                        {item.name ??
                                            `Empty ${toItemKind(item.kind)}`}
                                    </span>
                                    {isOld && (
                                        <span className="ml-auto shrink-0 text-sm text-muted-foreground">
                                            Already here
                                        </span>
                                    )}
                                </label>
                            </li>
                        );
                    })}

                    {results.hasNextPage && (
                        <li className="px-3 py-2">
                            <Button
                                variant="outline"
                                size="sm"
                                loading={results.isFetchingNextPage}
                                onClick={() => results.fetchNextPage()}
                            >
                                Show more
                            </Button>
                        </li>
                    )}
                </ul>
            </div>

            <DialogFooter>
                <Button
                    disabled={chosen.length === 0}
                    loading={isWorking}
                    onClick={() => onChoose(chosen)}
                >
                    {chosen.length === 0
                        ? "Add"
                        : `Add ${countOf(chosen.length, "thing")}`}
                </Button>
            </DialogFooter>
        </>
    );
}
