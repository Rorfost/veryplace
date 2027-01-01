"use client";

import { useState } from "react";
import { itemIcons } from "@/components/item-kinds";
import { Leaf, Shelf } from "@/components/leaf";
import { SaveForm } from "./save-form";
import { type SaveKind, saveKinds } from "./save-kinds";

/** The user saves an example thing, and its leaf comes up from behind the line below. */
export function SaveExample({ children }: { children: React.ReactNode }) {
    const [saved, setSaved] = useState<Partial<Record<SaveKind, string>>>({
        note: "Your first photo",
    });

    const hasAll = saveKinds.every(({ kind }) => saved[kind]);

    return (
        <>
            <div className="grid items-end gap-x-16 gap-y-10 lg:grid-cols-2">
                {children}

                <SaveForm
                    onSave={(kind, title) =>
                        setSaved((current) => ({ ...current, [kind]: title }))
                    }
                />
            </div>

            <ul className="mt-16 grid grid-cols-2 gap-y-6 sm:gap-y-12 lg:mt-22 lg:grid-cols-4">
                {saveKinds.map(({ kind, title, text }, index) => {
                    const Icon = itemIcons[kind];
                    const savedTitle = saved[kind];

                    return (
                        <li key={kind} className="min-w-0">
                            <Shelf>
                                <Leaf
                                    layer={index}
                                    position={savedTitle ? "up" : "low"}
                                >
                                    <Icon />
                                </Leaf>
                            </Shelf>

                            <div className="pt-6 pr-5 lg:pr-8">
                                <h3 className="font-display text-xl font-bold tracking-tight">
                                    {title}
                                </h3>
                                <p className="mt-1 text-pretty text-muted-foreground">
                                    {text}
                                </p>
                                <p className="mt-3 min-h-6 truncate font-medium">
                                    {savedTitle}
                                </p>
                            </div>
                        </li>
                    );
                })}
            </ul>

            <p aria-live="polite" className="sr-only">
                {hasAll && "Every kind of thing is in its place."}
            </p>
        </>
    );
}
