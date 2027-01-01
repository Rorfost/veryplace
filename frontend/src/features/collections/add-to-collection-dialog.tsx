import { useState } from "react";
import { PlusIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { SearchInput } from "@/components/ui/search-input";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { findGroups } from "@/features/groups/find-groups";
import { countOf } from "@/lib/count-of";
import { MAX_NAME } from "./collection-schema";
import { useAddThings, useCreateCollection, useRemoveThing } from "./mutations";
import { type ThingReference, useCollections, usePlaces } from "./queries";
import { SeenByOthers } from "./share/seen-by-others";

const CollectionIcon = itemIcons.collection;

/** The same limit as in the backend, for one request. */
const MAX_AT_ONCE = 100;

type AddToCollectionDialogProps = {
    things: ThingReference[];
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
    /** After several things went into a collection. */
    onAdded?: () => void;
};

/**
 * Chooses the collections of something. It is the same everywhere. One thing shows where it is, and
 * a click adds it or takes it out. Several things only go into the chosen collection.
 */
export function AddToCollectionDialog({
    things,
    isOpen,
    onOpenChange,
    onAdded,
}: AddToCollectionDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={onOpenChange}>
            <DialogContent>
                <DialogHeader>
                    <DialogTitle>Add to collection</DialogTitle>
                    {things.length > 1 && (
                        <DialogDescription>
                            {countOf(things.length, "thing")} will go into it.
                        </DialogDescription>
                    )}
                </DialogHeader>

                {things.length === 1 ? (
                    <CollectionsOfOne thing={things[0]} />
                ) : (
                    <CollectionForMany
                        things={things}
                        onDone={() => {
                            onOpenChange(false);
                            onAdded?.();
                        }}
                    />
                )}
            </DialogContent>
        </Dialog>
    );
}

function CollectionsOfOne({ thing }: { thing: ThingReference }) {
    const places = usePlaces(thing);
    const add = useAddThings();
    const remove = useRemoveThing();
    const isWorking = add.isPending || remove.isPending;

    async function change(collectionId: string) {
        const place = places.data?.find(
            (place) => place.collectionId === collectionId,
        );

        try {
            if (place) {
                await remove.mutateAsync(place);
            } else {
                await add.mutateAsync({ collectionId, things: [thing] });
            }
        } catch (error) {
            showProblem(error as Error);
        }
    }

    return (
        <CollectionChoice
            chosen={places.data?.map(({ collectionId }) => collectionId) ?? []}
            isWorking={isWorking || places.isPending}
            onChoose={change}
            renderBelow={(collectionId) => (
                <SeenByOthers thing={thing} collectionId={collectionId} />
            )}
        />
    );
}

type CollectionForManyProps = { things: ThingReference[]; onDone: () => void };

function CollectionForMany({ things, onDone }: CollectionForManyProps) {
    const add = useAddThings();

    async function addAll(collectionId: string, name: string) {
        try {
            for (let start = 0; start < things.length; start += MAX_AT_ONCE) {
                await add.mutateAsync({
                    collectionId,
                    things: things.slice(start, start + MAX_AT_ONCE),
                });
            }
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        onDone();
        toast.add({
            type: "success",
            title: `${countOf(things.length, "thing")} added to “${name}”`,
        });
    }

    return <CollectionChoice isWorking={add.isPending} onChoose={addAll} />;
}

type CollectionChoiceProps = {
    /** The IDs of the collections with a check. Without it, there are no checks. */
    chosen?: string[];
    isWorking: boolean;
    onChoose: (collectionId: string, name: string) => void;
    /** More about a chosen collection. */
    renderBelow?: (collectionId: string) => React.ReactNode;
};

/** Finds a collection by its name, or makes a new one with that name. */
function CollectionChoice({
    chosen,
    isWorking,
    onChoose,
    renderBelow,
}: CollectionChoiceProps) {
    const collections = useCollections();
    const create = useCreateCollection();
    const [typed, setTyped] = useState("");

    const name = typed.trim().replace(/\s+/g, " ");
    const { found, isNewName } = findGroups(
        collections.data?.map(({ id, name }) => ({ id, name })) ?? [],
        name,
    );

    async function createAndChoose() {
        try {
            const collection = await create.mutateAsync({ name });
            setTyped("");
            onChoose(collection.id, collection.name);
        } catch (error) {
            showProblem(error as Error);
        }
    }

    function chooseWithEnter(event: React.FormEvent) {
        event.preventDefault();

        if (isWorking || create.isPending || !name) {
            return;
        }

        if (found.length === 1) {
            onChoose(found[0].id, found[0].name);
        } else if (isNewName && found.length === 0) {
            void createAndChoose();
        }
    }

    return (
        <div className="flex min-h-0 flex-col gap-3">
            <form onSubmit={chooseWithEnter}>
                <SearchInput
                    label="Find or create a collection"
                    placeholder="Find or create a collection"
                    maxLength={MAX_NAME}
                    value={typed}
                    onChange={({ target }) => setTyped(target.value)}
                />
            </form>

            {collections.isPending && (
                <LoadingIndicator>Loading your collections…</LoadingIndicator>
            )}

            {collections.isLoadingError && (
                <p role="alert">{collections.error.message}</p>
            )}

            {collections.data?.length === 0 && !name && (
                <p className="text-pretty text-muted-foreground">
                    You have no collections yet. Type a name to create your
                    first one.
                </p>
            )}

            <ul className="-mx-3 flex max-h-80 min-h-0 flex-col overflow-y-auto overscroll-contain">
                {found.map(({ id, name }) =>
                    chosen ? (
                        <li key={id}>
                            <label className="flex min-h-control cursor-pointer items-center gap-3 rounded-lg px-3 py-2 font-medium hover:bg-accent">
                                <Checkbox
                                    checked={chosen.includes(id)}
                                    disabled={isWorking}
                                    onCheckedChange={() => onChoose(id, name)}
                                />
                                <span dir="auto" className="min-w-0 truncate">
                                    {name}
                                </span>
                            </label>
                            {chosen.includes(id) && (
                                <div className="pl-11">{renderBelow?.(id)}</div>
                            )}
                        </li>
                    ) : (
                        <li key={id}>
                            <Button
                                variant="ghost"
                                disabled={isWorking}
                                onClick={() => onChoose(id, name)}
                                className="w-full min-w-0 justify-start gap-3 px-3"
                            >
                                <CollectionIcon aria-hidden="true" />
                                <span dir="auto" className="min-w-0 truncate">
                                    {name}
                                </span>
                            </Button>
                        </li>
                    ),
                )}

                {collections.data && isNewName && (
                    <li>
                        <Button
                            variant="ghost"
                            loading={create.isPending}
                            onClick={createAndChoose}
                            className="w-full min-w-0 justify-start gap-3 px-3"
                        >
                            <PlusIcon aria-hidden="true" />
                            <span className="min-w-0 truncate">
                                Create “{name}”
                            </span>
                        </Button>
                    </li>
                )}
            </ul>
        </div>
    );
}
