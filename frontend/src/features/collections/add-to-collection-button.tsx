import { useState } from "react";
import { cn } from "cn";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { quietButton } from "@/features/groups/tag-picker";
import { AddToCollectionDialog } from "./add-to-collection-dialog";
import { type ThingReference, useCollections, usePlaces } from "./queries";

const CollectionIcon = itemIcons.collection;

type ThingCollectionsProps = { thing: ThingReference; className?: string };

/** On the page of a thing: in which collections it is, and a way to change that. */
export function ThingCollections({ thing, className }: ThingCollectionsProps) {
    const [isOpen, setIsOpen] = useState(false);
    const places = usePlaces(thing);
    const collections = useCollections();

    const names = collections.data
        ?.filter(({ id }) =>
            places.data?.some(({ collectionId }) => collectionId === id),
        )
        .map(({ name }) => name);

    return (
        <>
            <Button
                variant="ghost"
                aria-label={
                    names?.length
                        ? `Collections: ${names.join(", ")}`
                        : "Add to collection"
                }
                onClick={() => setIsOpen(true)}
                className={cn(quietButton, className)}
            >
                <CollectionIcon
                    aria-hidden="true"
                    className="mt-2.5 size-4 self-start"
                />

                {names?.length ? (
                    <span className="flex min-w-0 flex-wrap gap-1.5 py-1.5">
                        {names.map((name) => (
                            <span
                                key={name}
                                dir="auto"
                                className="max-w-full truncate rounded-md bg-soft px-2 py-0.5 text-soft-foreground"
                            >
                                {name}
                            </span>
                        ))}
                    </span>
                ) : (
                    <span>Add to collection</span>
                )}
            </Button>

            <AddToCollectionDialog
                things={[thing]}
                isOpen={isOpen}
                onOpenChange={setIsOpen}
            />
        </>
    );
}

type AddToCollectionButtonProps = {
    thing: ThingReference;
    /** So screen readers can tell the buttons of a list apart. */
    name: string;
};

/** The same for one line of a list, with only an icon. */
export function AddToCollectionButton({
    thing,
    name,
}: AddToCollectionButtonProps) {
    const [isOpen, setIsOpen] = useState(false);

    return (
        <>
            <Button
                variant="ghost"
                size="icon"
                aria-label={`Add ${name} to collection`}
                title="Add to collection"
                onClick={() => setIsOpen(true)}
                className="text-muted-foreground"
            >
                <CollectionIcon aria-hidden="true" />
            </Button>

            <AddToCollectionDialog
                things={[thing]}
                isOpen={isOpen}
                onOpenChange={setIsOpen}
            />
        </>
    );
}
