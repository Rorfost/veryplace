import { useRouter } from "next/navigation";
import { cn } from "cn";
import { Trash2Icon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons } from "@/components/item-kinds";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { toast } from "@/components/ui/toast";
import { toDayInSentence } from "@/lib/day-name";
import { daysLeft } from "./days-left";
import { useDeleteForever, useRestoreItem } from "./mutations";
import type { TrashedItem } from "./queries";
import { trashKinds } from "./trash-kinds";

type TrashedItemRowProps = {
    item: TrashedItem;
    /** When the list arrived, in milliseconds. */
    now: number;
    /** After the row is gone. */
    onGone: () => void;
};

/** One deleted thing, with everything that the user can still do with it. */
export function TrashedItemRow({ item, now, onGone }: TrashedItemRowProps) {
    const router = useRouter();
    const restore = useRestoreItem(item);
    const remove = useDeleteForever(item);

    const { kind, addressOf } = trashKinds[item.kind];
    const kindName = kind.charAt(0).toUpperCase() + kind.slice(1);
    const name = item.name ?? `Empty ${kind}`;
    const { text: timeLeft, isSoon } = daysLeft(item.restoreUntil, now);

    async function restoreItem() {
        try {
            await restore.mutateAsync();
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        onGone();
        toast.add({
            type: "success",
            title: `${kindName} restored`,
            actionProps: {
                children: "Open",
                onClick: () => router.push(addressOf(item.id)),
            },
        });
    }

    async function deleteItem() {
        await remove.mutateAsync();
        onGone();
    }

    return (
        <li className="flex items-start gap-4 border-b py-4 last:border-b-0">
            <IconBox icon={itemIcons[kind]} tone="quiet" />

            <div className="flex min-w-0 flex-1 flex-col gap-3 @lg:flex-row @lg:items-start @lg:justify-between @lg:gap-6">
                <div className="min-w-0">
                    <p
                        dir="auto"
                        className={cn(
                            "line-clamp-2 font-semibold wrap-anywhere",
                            item.name === null && "text-muted-foreground",
                        )}
                    >
                        {name}
                    </p>

                    <p className="flex flex-wrap gap-x-3 text-sm text-muted-foreground">
                        <span>
                            {kindName}, deleted{" "}
                            <time dateTime={item.deletedAt}>
                                {toDayInSentence(item.deletedAt, now)}
                            </time>
                        </span>
                        <span
                            className={cn(
                                "tabular-nums",
                                isSoon && "font-medium text-warning",
                            )}
                        >
                            {timeLeft}
                        </span>
                    </p>
                </div>

                <div className="flex shrink-0 items-center gap-2">
                    <Button
                        variant="outline"
                        size="sm"
                        loading={restore.isPending}
                        disabled={remove.isPending}
                        aria-label={`Restore ${name}`}
                        onClick={restoreItem}
                    >
                        Restore
                    </Button>

                    <ConfirmDialog
                        trigger={
                            <Button
                                variant="ghost"
                                size="icon-sm"
                                disabled={restore.isPending}
                                aria-label={`Delete ${name} forever`}
                                title="Delete forever"
                                className="text-muted-foreground"
                            >
                                <Trash2Icon aria-hidden="true" />
                            </Button>
                        }
                        title={`Delete this ${kind} forever?`}
                        description="Nobody can bring it back after that, also not our team."
                        confirmLabel="Delete forever"
                        destructive
                        onConfirm={deleteItem}
                        errorMessage={remove.error?.message}
                    />
                </div>
            </div>
        </li>
    );
}
