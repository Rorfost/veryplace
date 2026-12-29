import { LockIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { useChangePrivacy } from "../mutations";
import { type ThingReference, useCollections, usePlaces } from "../queries";

type SeenByOthersProps = { thing: ThingReference; collectionId: string };

/**
 * After something went into a collection that other people can open. It says so at once, and one
 * click keeps the thing private. In every other collection, it shows nothing.
 */
export function SeenByOthers({ thing, collectionId }: SeenByOthersProps) {
    const collections = useCollections();
    const isShared = collections.data?.some(
        ({ id, isShared }) => id === collectionId && isShared,
    );
    const places = usePlaces(thing, isShared);
    const change = useChangePrivacy();

    const place = places.data?.find(
        (place) => place.collectionId === collectionId,
    );

    if (!isShared || !place) {
        return null;
    }

    const isPrivate = change.isPending
        ? change.variables.isPrivate
        : place.isPrivate;

    return (
        <p className="flex flex-wrap items-center gap-x-1 text-sm text-muted-foreground">
            {isPrivate && (
                <LockIcon aria-hidden="true" className="mr-1 size-4" />
            )}
            {isPrivate
                ? "Only you can see this here."
                : "People with the link can see this."}
            <Button
                variant="ghost"
                size="sm"
                onClick={() =>
                    change.mutate(
                        {
                            collectionId,
                            placeId: place.placeId,
                            isPrivate: !isPrivate,
                        },
                        { onError: showProblem },
                    )
                }
            >
                {isPrivate ? "Show to visitors" : "Keep private"}
            </Button>
        </p>
    );
}
