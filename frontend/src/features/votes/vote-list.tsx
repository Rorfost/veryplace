import { useState } from "react";
import { MoreDetails } from "@/components/more-details";
import type { CollectionPlace } from "@/features/collections/collection-place";
import { countOf } from "@/lib/count-of";
import { useVotes } from "./queries";
import { VoteCard } from "./vote-card";

type VoteListProps = { place: CollectionPlace; className?: string };

/** The questions and votes of a collection. Without one, nothing is here. */
export function VoteList({ place, className }: VoteListProps) {
    const votes = useVotes(place).data?.votes ?? [];
    // A vote that ends while somebody looks at it stays where it is.
    const [seenOpen, setSeenOpen] = useState<string[]>([]);
    const isNew = votes.filter(
        ({ id, isEnded }) => !isEnded && !seenOpen.includes(id),
    );

    if (isNew.length > 0) {
        setSeenOpen([...seenOpen, ...isNew.map(({ id }) => id)]);
    }

    if (votes.length === 0) {
        return null;
    }

    const first = votes.filter(
        ({ id, isEnded, chosenId }) =>
            !isEnded || chosenId || seenOpen.includes(id),
    );
    const old = votes.filter((vote) => !first.includes(vote));

    return (
        <section aria-label="Votes" className={className}>
            {first.length > 0 && (
                <div className="flex flex-col gap-4">
                    {first.map((vote) => (
                        <VoteCard key={vote.id} place={place} vote={vote} />
                    ))}
                </div>
            )}

            {old.length > 0 && (
                <MoreDetails title={`${countOf(old.length, "vote")} ended`}>
                    <div className="flex flex-col gap-4">
                        {old.map((vote) => (
                            <VoteCard key={vote.id} place={place} vote={vote} />
                        ))}
                    </div>
                </MoreDetails>
            )}
        </section>
    );
}
