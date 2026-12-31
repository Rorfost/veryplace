"use client";

import { useState } from "react";
import { Logo } from "@/components/logo";
import { allViews, appViews, type AppView } from "./app-views";
import { useTaskList } from "./use-task-list";

/** A phone has space for four with their names. */
const phoneViews: AppView[] = ["today", "collections", "notes", "tasks"];

type MenuProps = {
    view: AppView;
    onViewChange: (view: AppView) => void;
};

/** A small working copy of the app, with example data. */
export function AppWindow() {
    const [view, setView] = useState<AppView>("collections");
    const taskList = useTaskList();
    const { View } = appViews[view];

    return (
        <div
            role="group"
            aria-label="A preview of VeryPlace with example data"
            className="grid h-140 grid-rows-[minmax(0,1fr)_auto] overflow-hidden rounded-xl border bg-background shadow-overlay md:h-150 md:grid-cols-[12.5rem_minmax(0,1fr)] md:grid-rows-1 lg:grid-cols-[14rem_minmax(0,1fr)]"
        >
            <SideMenu view={view} onViewChange={setView} />

            {/* The key starts the animation again for each view. */}
            <div
                key={view}
                className="min-h-0 min-w-0 overflow-y-auto motion-safe:animate-appear"
            >
                <View taskList={taskList} />
            </div>

            <PhoneBar view={view} onViewChange={setView} />
        </div>
    );
}

function SideMenu({ view, onViewChange }: MenuProps) {
    return (
        <div
            data-field="brand"
            className="hidden flex-col px-3 pt-5 pb-4 md:flex"
        >
            <Logo className="mx-3 mb-5 h-6 w-auto self-start" />

            {allViews.map((name) => {
                const { label, icon: Icon } = appViews[name];

                return (
                    <button
                        key={name}
                        type="button"
                        aria-pressed={name === view}
                        onClick={() => onViewChange(name)}
                        className="flex min-h-11 cursor-pointer items-center gap-3 rounded-lg px-3 font-medium text-muted-foreground transition-colors not-aria-pressed:hover:bg-muted not-aria-pressed:hover:text-foreground focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring aria-pressed:bg-leaf-4 aria-pressed:text-leaf-4-foreground motion-reduce:transition-none"
                    >
                        <Icon aria-hidden="true" className="size-5" />
                        {label}
                    </button>
                );
            })}

            <p className="mt-auto flex items-center gap-3 px-3 font-medium">
                <span
                    aria-hidden="true"
                    className="grid size-9 place-items-center rounded-lg bg-leaf-3 font-display text-lg font-bold text-leaf-3-foreground"
                >
                    R
                </span>
                Raj Patel
            </p>
        </div>
    );
}

function PhoneBar({ view, onViewChange }: MenuProps) {
    return (
        <div data-field="brand" className="flex md:hidden">
            {phoneViews.map((name) => {
                const { label, icon: Icon } = appViews[name];

                return (
                    <button
                        key={name}
                        type="button"
                        aria-pressed={name === view}
                        onClick={() => onViewChange(name)}
                        className="relative flex h-16 flex-1 cursor-pointer flex-col items-center justify-center gap-0.5 text-sm font-medium text-muted-foreground focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring aria-pressed:text-foreground aria-pressed:before:absolute aria-pressed:before:top-0 aria-pressed:before:h-1 aria-pressed:before:w-10 aria-pressed:before:rounded-b-full aria-pressed:before:bg-primary"
                    >
                        <Icon aria-hidden="true" className="size-5.5" />
                        {label}
                    </button>
                );
            })}
        </div>
    );
}
