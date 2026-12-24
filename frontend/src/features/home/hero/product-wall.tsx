"use client";

import { useState } from "react";
import { cn } from "cn";
import { Tile, TileDrawing, type BlockColor } from "@/components/tile";
import type { TileName } from "@/components/tile-drawings";
import { AppPreview, type AppView } from "./app-preview";

/**
 * The app in the middle of a wall of tiles. The tiles with a name open a part of the app.
 *
 * Large screens have 10 columns, and every tile has its fixed place. Smaller ones have 6 or 4, and
 * the tiles follow each other: first those that open something, then the app, then the pictures.
 */
export function ProductWall() {
    const [view, setView] = useState<AppView>("today");

    const openers = { currentView: view, onOpen: setView };

    return (
        <div className="grid auto-rows-[25cqw] grid-cols-4 grid-rows-[25cqw_35rem] sm:auto-rows-[16.667cqw] sm:grid-cols-6 sm:grid-rows-none xl:auto-rows-[10cqw] xl:grid-cols-10">
            <ViewTile
                {...openers}
                view="notes"
                label="Notes"
                drawing="note"
                color="cobalt"
                className="xl:col-start-1 xl:row-start-1"
            />
            <DateTile />
            <ViewTile
                {...openers}
                view="today"
                label="Today"
                drawing="symbol"
                color="sky"
                className="order-2 col-span-2 row-span-2 sm:hidden xl:order-none xl:col-start-1 xl:row-start-2 xl:grid"
            />
            <ViewTile
                {...openers}
                view="tasks"
                label="Tasks"
                drawing="task"
                color="ink"
                className="xl:col-start-1 xl:row-start-4"
            />
            <ViewTile
                {...openers}
                view="bookmarks"
                label="Bookmarks"
                drawing="bookmark"
                color="cobalt"
                className="xl:col-start-2 xl:row-start-4"
            />

            <div className="order-1 col-span-4 grid min-h-0 min-w-0 bg-brand p-2.5 sm:col-span-6 sm:row-span-4 sm:p-3 lg:row-span-3 xl:order-none xl:col-start-3 xl:row-span-4 xl:row-start-1 xl:p-[1cqw]">
                <AppPreview view={view} onViewChange={setView} />
            </div>

            <ViewTile
                {...openers}
                view="files"
                label="Files"
                drawing="file"
                color="ink"
                className="xl:col-start-9 xl:row-start-1"
            />
            <ViewTile
                {...openers}
                view="search"
                label="Search"
                drawing="search"
                color="sky"
                className="order-3 sm:order-none xl:col-start-10 xl:row-start-1"
            />
            <OpensTile />
            <ViewTile
                {...openers}
                view="shared"
                label="Shared"
                drawing="link"
                color="cobalt"
                className="order-3 sm:order-none xl:col-start-9 xl:row-start-3"
            />
            <Tile
                drawing="code"
                color="mist"
                className="order-2 hidden sm:grid xl:order-none xl:col-start-10 xl:row-start-3"
            />
            <Tile
                drawing="lock"
                color="sky"
                className="order-3 sm:order-2 xl:order-none xl:col-start-9 xl:row-start-4"
            />
            <Tile
                drawing="eye"
                color="ink"
                className="order-3 sm:order-2 xl:order-none xl:col-start-10 xl:row-start-4"
            />
        </div>
    );
}

type ViewTileProps = {
    view: AppView;
    currentView: AppView;
    onOpen: (view: AppView) => void;
    label: string;
    drawing: TileName;
    color: BlockColor;
    className: string;
};

/** Opens its part of the app. The one that is open is Coral, or has a Coral frame. */
function ViewTile({
    view,
    currentView,
    onOpen,
    label,
    drawing,
    color,
    className,
}: ViewTileProps) {
    const isOpen = view === currentView;
    const isSymbol = drawing === "symbol";

    return (
        <button
            type="button"
            aria-pressed={isOpen}
            data-block={isOpen && !isSymbol ? "coral" : color}
            onClick={() => onOpen(view)}
            className={cn(
                "group/tile relative grid min-h-0 cursor-pointer place-items-center overflow-hidden transition-colors duration-300 focus-visible:outline-3 focus-visible:-outline-offset-6 motion-reduce:transition-none",
                "after:absolute after:inset-0 after:transition-shadow after:duration-300 motion-reduce:after:transition-none",
                isOpen &&
                    isSymbol &&
                    "after:inset-ring-5 after:inset-ring-highlight",
                className,
            )}
        >
            <TileDrawing name={drawing} />
            <span className="absolute bottom-1 left-2 text-[clamp(0.75rem,0.95cqw,1rem)] font-semibold sm:bottom-[0.6em] sm:left-[0.9em]">
                {label}
            </span>
        </button>
    );
}

function DateTile() {
    return (
        <div
            aria-hidden="true"
            data-block="mist"
            className="order-2 hidden flex-col items-center justify-center gap-[0.3em] leading-none sm:flex xl:order-none xl:col-start-2 xl:row-start-1"
        >
            <span className="text-[clamp(0.8125rem,1cqw,1.0625rem)] font-semibold">
                Friday
            </span>
            <span className="font-display text-[7cqw] font-bold tracking-[-0.04em] xl:text-[4.4cqw]">
                14
            </span>
        </div>
    );
}

const opensPerDay = [30, 45, 25, 60, 50, 80, 100];

/** How often people opened one shared link this week. */
function OpensTile() {
    return (
        <div
            aria-hidden="true"
            data-block="peach"
            className="group/tile order-2 col-span-2 hidden min-h-0 flex-col justify-between px-[1.2em] py-[1.1em] text-[clamp(0.8125rem,1cqw,1.0625rem)] sm:flex xl:order-none xl:col-start-9 xl:row-start-2"
        >
            <span className="text-[1.15em] font-semibold">/goa-photos</span>

            <span className="flex h-2/5 items-end gap-[0.35em]">
                {opensPerDay.map((height, index) => (
                    <span
                        key={index}
                        className="flex-1 origin-bottom bg-current/30 last:bg-highlight motion-safe:group-hover/tile:animate-grow"
                        style={{
                            height: `${height}%`,
                            animationDelay: `${index * 40}ms`,
                        }}
                    />
                ))}
            </span>

            <span>38 opens this week</span>
        </div>
    );
}
