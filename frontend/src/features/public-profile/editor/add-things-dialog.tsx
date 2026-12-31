import { CheckIcon } from "lucide-react";
import { itemIcons, toItemKind } from "@/components/item-kinds";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useSharedByMe } from "@/features/access/queries";
import { useLinks } from "@/features/sharing/links/queries";
import { useTexts } from "@/features/sharing/texts/queries";
import { withoutScheme } from "@/lib/short-address";
import { useShowOnProfile } from "../mutations";
import type { MyProfileThing, ProfileThingKind } from "../queries";

type AddThingsDialogProps = {
    /** What is already on the page. */
    things: MyProfileThing[];
    isOpen: boolean;
    onOpenChange: (isOpen: boolean) => void;
};

/** Everything of the user that has an open link. */
export function AddThingsDialog({
    things,
    isOpen,
    onOpenChange,
}: AddThingsDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={onOpenChange}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>Add something to your page</DialogTitle>
                    <DialogDescription>
                        Here is everything of yours that has an open link.
                    </DialogDescription>
                </DialogHeader>

                <OpenThings
                    isOnPage={(id) => things.some((thing) => thing.id === id)}
                />
            </DialogContent>
        </Dialog>
    );
}

type Candidate = { kind: ProfileThingKind; id: string; name: string };

type Rules = {
    status: string;
    hasPassword: boolean;
    expiresAt: string | null;
    maxOpens: number | null;
};

const isOpenForEverybody = (rules: Rules) =>
    rules.status === "ACTIVE" &&
    !rules.hasPassword &&
    rules.expiresAt === null &&
    rules.maxOpens === null;

/** Each kind has its own list. The backend checks every choice again. */
function useCandidates() {
    const shared = useSharedByMe();
    const links = useLinks({ search: "", show: "working" });
    const texts = useTexts();
    const lists = [shared, links, texts];

    const candidates: Candidate[] = [
        ...(shared.data?.items ?? [])
            .filter(({ hasLink, isClosed }) => hasLink && !isClosed)
            .map(({ kind, itemId, name }) => ({
                kind: kind as ProfileThingKind,
                id: itemId,
                name: name || `Empty ${toItemKind(kind)}`,
            })),
        ...(links.data?.pages.flatMap(({ items }) => items) ?? [])
            .filter(isOpenForEverybody)
            .map(({ id, targetUrl }) => ({
                kind: "LINK" as const,
                id,
                name: withoutScheme(targetUrl),
            })),
        ...(texts.data?.pages.flatMap(({ items }) => items) ?? [])
            .filter(isOpenForEverybody)
            .map(({ id, title, preview }) => ({
                kind: "TEXT" as const,
                id,
                name: title ?? preview,
            })),
    ];

    return {
        candidates,
        isPending: lists.some(({ isPending }) => isPending),
        problem: lists.find(({ isLoadingError }) => isLoadingError)?.error,
        hasMore: links.hasNextPage || texts.hasNextPage,
        isLoadingMore: links.isFetchingNextPage || texts.isFetchingNextPage,
        loadMore: () => {
            if (links.hasNextPage) {
                void links.fetchNextPage();
            }

            if (texts.hasNextPage) {
                void texts.fetchNextPage();
            }
        },
    };
}

function OpenThings({ isOnPage }: { isOnPage: (id: string) => boolean }) {
    const { candidates, isPending, problem, ...more } = useCandidates();
    const show = useShowOnProfile();

    if (isPending) {
        return <LoadingIndicator>Loading…</LoadingIndicator>;
    }

    if (problem) {
        return <p role="alert">{problem.message}</p>;
    }

    if (candidates.length === 0 && !more.hasMore) {
        return (
            <p className="text-pretty text-muted-foreground">
                Nothing of yours has an open link yet. Open a collection, a note
                or a file, choose “Share” and make a link. Then it is here.
            </p>
        );
    }

    return (
        <ul className="-mx-3 max-h-96 overflow-y-auto overscroll-contain">
            {candidates.map(({ kind, id, name }) => {
                const Icon = itemIcons[toItemKind(kind)];

                return (
                    <li
                        key={id}
                        className="flex min-h-13 items-center gap-3 px-3 py-1.5"
                    >
                        <Icon
                            aria-hidden="true"
                            className="size-5 shrink-0 text-muted-foreground"
                        />
                        <span
                            dir="auto"
                            className="min-w-0 flex-1 truncate font-medium"
                        >
                            {name}
                        </span>
                        {isOnPage(id) ? (
                            <span className="flex items-center gap-1.5 px-3 text-sm text-muted-foreground">
                                <CheckIcon
                                    aria-hidden="true"
                                    className="size-4"
                                />
                                On the page
                            </span>
                        ) : (
                            <Button
                                variant="outline"
                                size="sm"
                                aria-label={`Add ${name}`}
                                loading={
                                    show.isPending &&
                                    show.variables.thingId === id
                                }
                                onClick={() =>
                                    show.mutate(
                                        { kind, thingId: id, isShown: true },
                                        { onError: showProblem },
                                    )
                                }
                            >
                                Add
                            </Button>
                        )}
                    </li>
                );
            })}

            {more.hasMore && (
                <li className="px-3 py-2">
                    <Button
                        variant="outline"
                        size="sm"
                        loading={more.isLoadingMore}
                        onClick={more.loadMore}
                    >
                        Show more
                    </Button>
                </li>
            )}
        </ul>
    );
}
