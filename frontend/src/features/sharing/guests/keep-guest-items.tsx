"use client";

import { useId } from "react";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/form";
import { toast } from "@/components/ui/toast";
import { countOf } from "@/lib/count-of";
import { ForgetGuestItems } from "./forget-guest-items";
import { type GuestItem, toPath, useGuestItems } from "./guest-items";
import { useKeepGuestItems } from "./mutations";

const SHOWN_ITEMS = 5;

/**
 * After the login: offers to move everything that this browser shared before into the account. It
 * asks, because on a shared computer the things may belong to another person.
 */
export function KeepGuestItems({ className }: { className?: string }) {
    const items = useGuestItems();
    const keep = useKeepGuestItems();
    const titleId = useId();

    if (!items?.length) {
        return null;
    }

    const more = items.length - SHOWN_ITEMS;

    return (
        <section aria-labelledby={titleId} className={className}>
            <div className="max-w-3xl rounded-xl border bg-card p-5 motion-safe:animate-appear sm:p-6">
                <h2
                    id={titleId}
                    className="font-display text-xl font-bold tracking-tight"
                >
                    Keep what you shared before?
                </h2>

                <p className="mt-1.5 max-w-prose text-pretty text-muted-foreground">
                    Someone shared this in this browser without an account. If
                    it was you, keep it. The links stay the same, and nothing
                    ends after 30 days.
                </p>

                <ul className="mt-4 flex flex-col gap-2">
                    {items.slice(0, SHOWN_ITEMS).map((item) => (
                        <KeptItem key={item.id} item={item} />
                    ))}
                </ul>

                {more > 0 && (
                    <p className="mt-2 text-muted-foreground">
                        And {more.toLocaleString("en")} more
                    </p>
                )}

                <div className="mt-5 flex flex-col gap-4">
                    <FormError>{keep.error?.message}</FormError>

                    <div className="flex flex-wrap gap-3">
                        <Button
                            loading={keep.isPending}
                            onClick={() =>
                                keep.mutate(items, { onSuccess: sayResult })
                            }
                        >
                            Keep them
                        </Button>
                        <ForgetGuestItems items={items} />
                    </div>
                </div>
            </div>
        </section>
    );
}

function KeptItem({ item }: { item: GuestItem }) {
    const Icon = itemIcons[item.kind];

    return (
        <li className="flex items-center gap-3">
            <Icon
                aria-hidden="true"
                className="size-5 shrink-0 text-muted-foreground"
            />
            <p className="min-w-0 truncate">
                <span className="font-semibold">{toPath(item)}</span>
                <span className="ml-3 text-muted-foreground">{item.label}</span>
            </p>
        </li>
    );
}

function sayResult(count: number) {
    if (count === 0) {
        toast.add({
            type: "info",
            title: "They do not exist any more",
            description: "Someone deleted them, or their time was over.",
        });
        return;
    }

    toast.add({
        type: "success",
        title: `${countOf(count, "thing")} moved into your account`,
        description: "You find them under Links and Texts.",
    });
}
