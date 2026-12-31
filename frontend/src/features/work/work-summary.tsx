import { useState } from "react";
import { UsersIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import type { CollectionPlace } from "@/features/collections/collection-place";
import type { Work } from "./queries";
import { WhoDoesWhat } from "./who-does-what";
import { isInUse, isSecret, toProgress } from "./work-words";

type WorkSummaryProps = {
    place: CollectionPlace;
    work: Work | undefined;
    /** The names of the things, for the list. */
    nameOf: (placeId: string) => string;
    today: string;
    isOwner: boolean;
};

/** One quiet line above the things, such as "7 of 12 done, 2 are late". */
export function WorkSummary({
    place,
    work,
    nameOf,
    today,
    isOwner,
}: WorkSummaryProps) {
    const [isOpen, setIsOpen] = useState(false);

    if (work && isSecret(work)) {
        return (
            <p className="mb-2 max-w-prose text-pretty text-muted-foreground">
                {isOwner
                    ? "This is a wish list. Your guests see what is taken, and you do not."
                    : work.isHidden
                      ? "This is a wish list. Log in to see what is still free."
                      : "This is a wish list. The owner does not see what is taken, so take something without a worry."}
            </p>
        );
    }

    if (!work || !isInUse(work) || work.places.length === 0) {
        return null;
    }

    return (
        <div className="mb-2 flex flex-wrap items-center justify-between gap-x-4 gap-y-1">
            <p className="font-medium tabular-nums">
                {toProgress(work.places, today)}
            </p>
            {!work.isHidden && (
                <Button
                    variant="outline"
                    size="sm"
                    onClick={() => setIsOpen(true)}
                >
                    <UsersIcon aria-hidden="true" />
                    Who does what
                </Button>
            )}
            <WhoDoesWhat
                place={place}
                work={work}
                nameOf={nameOf}
                today={today}
                isOpen={isOpen}
                onClose={() => setIsOpen(false)}
            />
        </div>
    );
}
