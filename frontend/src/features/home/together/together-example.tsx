"use client";

import { useState } from "react";
import { EyeIcon, LockIcon } from "lucide-react";
import { itemIcons } from "@/components/item-kinds";
import { Leaf, Shelf } from "@/components/leaf";
import { Button } from "@/components/ui/button";
import { itemNames } from "../item-names";
import { type SampleItem, sampleCollection } from "../sample-data";

const items: SampleItem[] = sampleCollection.sections.flatMap(
    ({ items }) => items,
);

const CollectionIcon = itemIcons.collection;

/** The collection of one person on one side, and what a friend sees of it on the other. */
export function TogetherExample() {
    const [hidden, setHidden] = useState(["goa-tickets.pdf"]);

    const toggle = (title: string) =>
        setHidden((hidden) =>
            hidden.includes(title)
                ? hidden.filter((other) => other !== title)
                : [...hidden, title],
        );

    return (
        <div className="mt-14 grid grid-cols-1 items-center gap-y-6 lg:mt-18 lg:grid-cols-[minmax(0,1fr)_11rem_minmax(0,1fr)]">
            <div className="rounded-xl border bg-card p-5 sm:p-8">
                <p className="text-muted-foreground">Your collection</p>
                <Title />

                <ul className="mt-4">
                    {items.map((item) => (
                        <OwnItem
                            key={item.title}
                            item={item}
                            isHidden={hidden.includes(item.title)}
                            onToggle={() => toggle(item.title)}
                        />
                    ))}
                </ul>
            </div>

            <Shelf className="justify-center max-lg:mx-auto max-lg:w-3/4">
                <Leaf position="up">
                    <CollectionIcon />
                </Leaf>
            </Shelf>

            <div className="overflow-hidden rounded-xl border bg-card">
                <p className="truncate bg-muted px-4.5 py-3 text-sm text-muted-foreground">
                    {sampleCollection.link}
                </p>

                {/* As high as the list with all things, so the page does not jump. */}
                <div className="min-h-105 p-5 sm:p-8">
                    <p className="text-muted-foreground">
                        What your friends see
                    </p>
                    <Title />

                    <ul className="mt-4" aria-live="polite">
                        {items
                            .filter(({ title }) => !hidden.includes(title))
                            .map((item) => (
                                <li
                                    key={item.title}
                                    className="flex min-h-14 items-center gap-3 border-t motion-safe:animate-appear"
                                >
                                    <ItemWords item={item} />
                                    <span className="ml-auto text-sm whitespace-nowrap text-muted-foreground">
                                        {item.detail}
                                    </span>
                                </li>
                            ))}
                    </ul>
                </div>
            </div>
        </div>
    );
}

function Title() {
    return (
        <p className="mt-1 font-display text-3xl font-bold tracking-tight">
            {sampleCollection.name}
        </p>
    );
}

function ItemWords({ item: { kind, title } }: { item: SampleItem }) {
    const Icon = itemIcons[kind];

    return (
        <>
            <Icon
                aria-hidden="true"
                className="size-5 shrink-0 text-muted-foreground"
            />
            <span className="min-w-0 truncate font-medium">
                <span className="sr-only">{itemNames[kind]}: </span>
                {title}
            </span>
        </>
    );
}

type OwnItemProps = {
    item: SampleItem;
    isHidden: boolean;
    onToggle: () => void;
};

function OwnItem({ item, isHidden, onToggle }: OwnItemProps) {
    const state = isHidden ? "Private" : "Visible";

    return (
        <li className="flex min-h-14 items-center gap-3 border-t">
            <ItemWords item={item} />
            <Button
                variant="ghost"
                size="sm"
                aria-label={`${state}: ${item.title}`}
                onClick={onToggle}
                className="-mr-3 ml-auto shrink-0 text-muted-foreground"
            >
                {isHidden ? (
                    <LockIcon aria-hidden="true" />
                ) : (
                    <EyeIcon aria-hidden="true" />
                )}
                {state}
            </Button>
        </li>
    );
}
