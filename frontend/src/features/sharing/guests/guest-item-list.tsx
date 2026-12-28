import { useId, useRef } from "react";
import { Trash2Icon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { CopyButton } from "@/components/ui/copy-button";
import { ForgetGuestItems } from "./forget-guest-items";
import {
    describeEnd,
    type GuestItem,
    toPath,
    useGuestItems,
} from "./guest-items";
import { useDeleteGuestItem } from "./mutations";

/** What this browser shared without an account. Without anything, there is nothing to see. */
export function GuestItemList() {
    const items = useGuestItems();
    const titleId = useId();
    const heading = useRef<HTMLHeadingElement>(null);

    if (!items?.length) {
        return null;
    }

    return (
        <section
            aria-labelledby={titleId}
            className="motion-safe:animate-appear"
        >
            <h2
                ref={heading}
                id={titleId}
                tabIndex={-1}
                className="font-display text-2xl font-bold tracking-tight outline-none"
            >
                Shared in this browser
            </h2>

            <p className="mt-2 max-w-prose text-pretty text-muted-foreground">
                Only this browser knows them. If other people use this computer,
                they see them here too.
            </p>

            <ul className="mt-4">
                {items.map((item) => (
                    <GuestItemRow
                        key={item.id}
                        item={item}
                        // The row had the focus, and it is gone.
                        onDeleted={() => heading.current?.focus()}
                    />
                ))}
            </ul>

            <div className="mt-4">
                <ForgetGuestItems items={items} />
            </div>
        </section>
    );
}

type GuestItemRowProps = {
    item: GuestItem;
    onDeleted: () => void;
};

function GuestItemRow({ item, onDeleted }: GuestItemRowProps) {
    const remove = useDeleteGuestItem(item);
    const path = toPath(item);

    async function deleteItem() {
        await remove.mutateAsync();
        onDeleted();
    }

    return (
        <li className="flex items-start gap-4 border-b py-4">
            <IconBox icon={itemIcons[item.kind]} />

            <div className="min-w-0 flex-1">
                <a
                    href={item.shortUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="rounded-sm font-semibold wrap-anywhere underline-offset-4 outline-offset-2 outline-ring hover:underline focus-visible:outline-2"
                >
                    {path}
                </a>
                <p className="truncate text-muted-foreground">{item.label}</p>
                <p className="mt-0.5 text-sm text-muted-foreground">
                    {describeEnd(item)}
                </p>
            </div>

            <div className="-my-0.5 flex shrink-0">
                <CopyButton
                    text={item.shortUrl}
                    label={`Copy link ${path}`}
                    hasOnlyIcon
                    variant="ghost"
                />
                <ConfirmDialog
                    trigger={
                        <Button
                            variant="ghost"
                            size="icon"
                            aria-label={`Delete ${path}`}
                        >
                            <Trash2Icon aria-hidden="true" />
                        </Button>
                    }
                    title={`Delete this ${item.kind}?`}
                    description="Its link stops at once, for everyone. You cannot undo this."
                    confirmLabel={`Delete ${item.kind}`}
                    destructive
                    onConfirm={deleteItem}
                    errorMessage={remove.error?.message}
                />
            </div>
        </li>
    );
}
