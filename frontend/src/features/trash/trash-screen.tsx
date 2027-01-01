"use client";

import { useRef } from "react";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { PageHeading } from "@/components/page-heading";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { LoadingIndicator } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { useEmptyTrash } from "./mutations";
import { useTrash } from "./queries";
import { TrashedItemRow } from "./trashed-item-row";

/** Everything that the user deleted in the last 30 days. */
export function TrashScreen() {
    const trash = useTrash();
    const items = trash.data?.pages.flatMap((page) => page.items) ?? [];
    const content = useRef<HTMLDivElement>(null);

    // The button that was pressed is gone, so the focus needs a new place.
    const focusContent = () => content.current?.focus();

    return (
        <div className="@container max-w-4xl">
            <div className="flex min-h-control flex-wrap items-center justify-between gap-4">
                <PageHeading>Trash</PageHeading>
                {items.length > 0 && (
                    <EmptyTrashButton onEmpty={focusContent} />
                )}
            </div>

            <div
                ref={content}
                role="region"
                aria-label="Deleted items"
                tabIndex={-1}
                className="mt-6 rounded-sm outline-offset-4 outline-ring focus-visible:outline-2"
            >
                {trash.isPending ? (
                    <LoadingIndicator>Loading your trash…</LoadingIndicator>
                ) : trash.isLoadingError ? (
                    <LoadingProblem
                        title="We could not load your trash"
                        message={trash.error.message}
                        loading={trash.isFetching}
                        onTryAgain={() => trash.refetch()}
                    />
                ) : items.length === 0 && !trash.hasNextPage ? (
                    <NoItemsYet text="The trash is empty. Notes, tasks, bookmarks and files that you delete wait here for 30 days, so you can bring them back." />
                ) : (
                    <>
                        <ul>
                            {items.map((item) => (
                                <TrashedItemRow
                                    key={item.id}
                                    item={item}
                                    now={trash.dataUpdatedAt}
                                    onGone={focusContent}
                                />
                            ))}
                        </ul>

                        <ListEnd
                            className="mt-4"
                            query={trash}
                            shown={`${countOf(items.length, "item")} shown`}
                            problem="We could not load the older items"
                        >
                            {!trash.hasNextPage &&
                                "After 30 days, an item leaves the trash and is gone for good."}
                        </ListEnd>
                    </>
                )}
            </div>
        </div>
    );
}

function EmptyTrashButton({ onEmpty }: { onEmpty: () => void }) {
    const empty = useEmptyTrash();

    async function emptyTrash() {
        await empty.mutateAsync();

        onEmpty();
        toast.add({ type: "success", title: "The trash is empty" });
    }

    return (
        <ConfirmDialog
            trigger={<Button variant="outline">Empty trash</Button>}
            title="Empty the trash?"
            description="Everything in it is deleted forever, also older items further down. Nobody can bring it back after that, also not our team."
            confirmLabel="Empty trash"
            destructive
            onConfirm={emptyTrash}
            errorMessage={empty.error?.message}
        />
    );
}
