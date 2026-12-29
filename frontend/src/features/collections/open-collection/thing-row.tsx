import { useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { Reorder, useDragControls } from "motion/react";
import { cn } from "cn";
import {
    ArrowDownIcon,
    ArrowUpIcon,
    CircleMinusIcon,
    EllipsisIcon,
    GripVerticalIcon,
} from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { itemIcons } from "@/components/item-kinds";
import { RowLink } from "@/components/row-link";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import {
    Menu,
    MenuContent,
    MenuItem,
    MenuSeparator,
    MenuTrigger,
} from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { useChangeTask } from "@/features/tasks/mutations";
import { DoneBox } from "@/features/tasks/task-checkbox";
import { AddToCollectionDialog } from "../add-to-collection-dialog";
import { describeThing } from "../describe-thing";
import { reloadCollections, usePutBack, useRemoveThing } from "../mutations";
import type { PlacedThing } from "../queries";

const CollectionIcon = itemIcons.collection;

type ThingRowProps = {
    thing: PlacedThing;
    /** The thing above it, so "Undo" finds the old place. */
    previous?: PlacedThing;
    collectionId: string;
    /** The day where the user is. */
    today: string;
    isFirst: boolean;
    isLast: boolean;
    onMove: (placeId: string, steps: number) => void;
    onDrop: (placeId: string) => void;
};

/** One thing in a collection. A click on any place of the row opens it. */
export function ThingRow({
    thing,
    previous,
    collectionId,
    today,
    isFirst,
    isLast,
    onMove,
    onDrop,
}: ThingRowProps) {
    const { placeId } = thing;
    const drag = useDragControls();
    const { kind, name, details, href, isWebsite } = describeThing(
        thing,
        collectionId,
        today,
    );
    const isDone = thing.task?.isDone ?? false;

    function moveWithKeys(event: React.KeyboardEvent) {
        const steps = { ArrowUp: -1, ArrowDown: 1 }[event.key];

        if (steps) {
            // Otherwise the page scrolls.
            event.preventDefault();
            onMove(placeId, steps);
        }
    }

    return (
        <Reorder.Item
            value={placeId}
            dragListener={false}
            dragControls={drag}
            onDragEnd={() => onDrop(placeId)}
            whileDrag={{ zIndex: 10 }}
            className="group relative flex items-start gap-3 rounded-lg bg-background px-3 py-3 transition-colors duration-150 hover:bg-muted motion-reduce:transition-none"
        >
            {thing.kind === "TASK" ? (
                <TaskBox taskId={thing.id} name={name} isDone={isDone} />
            ) : (
                <IconBox icon={itemIcons[kind]} />
            )}

            <div className="min-w-0 flex-1 self-center">
                <RowLink href={href} isWebsite={isWebsite}>
                    <span
                        dir="auto"
                        className={cn(
                            "line-clamp-2",
                            isDone && "text-muted-foreground line-through",
                        )}
                    >
                        {name}
                    </span>
                </RowLink>

                {details && (
                    <p
                        dir="auto"
                        className="truncate text-sm text-muted-foreground"
                    >
                        {details}
                    </p>
                )}
            </div>

            <button
                aria-label={`Move ${name}. Use the up and down arrow keys.`}
                title="Drag to move"
                onPointerDown={(event) => drag.start(event)}
                onKeyDown={moveWithKeys}
                // "touch-none", so the page does not scroll while a finger moves the thing.
                className="relative z-10 -mr-2 flex h-10 w-9 shrink-0 cursor-grab touch-none items-center justify-center rounded-sm text-muted-foreground focus-visible:outline-2 focus-visible:outline-ring active:cursor-grabbing pointer-fine:opacity-0 pointer-fine:group-hover:opacity-100 pointer-fine:focus-visible:opacity-100"
            >
                <GripVerticalIcon aria-hidden="true" className="size-5" />
            </button>

            <ThingActions
                thing={thing}
                previous={previous}
                name={name}
                collectionId={collectionId}
                isFirst={isFirst}
                isLast={isLast}
                onMove={onMove}
            />
        </Reorder.Item>
    );
}

type TaskBoxProps = { taskId: string; name: string; isDone: boolean };

/** In place of the icon, because it says "task" too. */
function TaskBox({ taskId, name, isDone }: TaskBoxProps) {
    const queryClient = useQueryClient();
    const change = useChangeTask(taskId);

    // The user sees the click at once, and not only after the collection loads again.
    const isDoneNow = change.isPending ? change.variables.done! : isDone;

    return (
        <span className="z-10 grid size-10 shrink-0 place-items-center">
            <DoneBox
                title={name}
                isDone={isDoneNow}
                onChange={(done) =>
                    change
                        .mutateAsync({ done })
                        .then(() => reloadCollections(queryClient))
                        // "useChangeTask" shows the problem.
                        .catch(() => {})
                }
            />
        </span>
    );
}

type ThingActionsProps = Pick<
    ThingRowProps,
    "thing" | "previous" | "collectionId" | "isFirst" | "isLast" | "onMove"
> & { name: string };

function ThingActions({
    thing,
    previous,
    name,
    collectionId,
    isFirst,
    isLast,
    onMove,
}: ThingActionsProps) {
    const { placeId } = thing;
    const [isAdding, setIsAdding] = useState(false);
    const remove = useRemoveThing();
    const putBack = usePutBack(collectionId);

    async function takeOut() {
        try {
            await remove.mutateAsync({ collectionId, placeId });
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        toast.add({
            type: "success",
            title: "Taken out of this collection",
            description: `“${name}” is not deleted.`,
            actionProps: {
                children: "Undo",
                onClick: () =>
                    putBack
                        .mutateAsync({ thing, after: previous })
                        .catch(showProblem),
            },
        });
    }

    return (
        <div className="relative z-10 -my-0.5 -mr-2 shrink-0">
            <Menu>
                <MenuTrigger
                    aria-label={`More for ${name}`}
                    title="More"
                    render={
                        <Button
                            variant="ghost"
                            size="icon"
                            className="text-muted-foreground"
                        />
                    }
                >
                    <EllipsisIcon aria-hidden="true" />
                </MenuTrigger>

                <MenuContent align="end">
                    <MenuItem
                        disabled={isFirst}
                        onClick={() => onMove(placeId, -1)}
                    >
                        <ArrowUpIcon aria-hidden="true" />
                        Move up
                    </MenuItem>
                    <MenuItem
                        disabled={isLast}
                        onClick={() => onMove(placeId, 1)}
                    >
                        <ArrowDownIcon aria-hidden="true" />
                        Move down
                    </MenuItem>

                    <MenuSeparator />

                    <MenuItem onClick={() => setIsAdding(true)}>
                        <CollectionIcon aria-hidden="true" />
                        Add to collection
                    </MenuItem>
                    <MenuItem onClick={takeOut} disabled={remove.isPending}>
                        <CircleMinusIcon aria-hidden="true" />
                        Take out of this collection
                    </MenuItem>
                </MenuContent>
            </Menu>

            <AddToCollectionDialog
                things={[thing]}
                isOpen={isAdding}
                onOpenChange={setIsAdding}
            />
        </div>
    );
}
