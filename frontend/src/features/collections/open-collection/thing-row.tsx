import { useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { Reorder, useDragControls } from "motion/react";
import { cn } from "cn";
import {
    ArrowDownIcon,
    ArrowUpDownIcon,
    ArrowUpIcon,
    CircleMinusIcon,
    EllipsisIcon,
    EyeIcon,
    EyeOffIcon,
    GripVerticalIcon,
    LockIcon,
    PencilIcon,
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
import { canEdit, canOnlyAdd, isMine } from "@/features/access/own-thing";
import { useEditBookmark } from "@/features/bookmarks/use-edit-bookmark";
import { useChangeTask } from "@/features/tasks/mutations";
import { DoneBox } from "@/features/tasks/task-checkbox";
import type { Work } from "@/features/work/queries";
import { useWorkMenu } from "@/features/work/work-menu";
import { WorkOnThing } from "@/features/work/work-on-thing";
import { AddToCollectionDialog } from "../add-to-collection-dialog";
import { describeThing } from "../describe-thing";
import { CardPicture, galleryCard } from "../look/gallery";
import type { Picture } from "../look/pictures";
import {
    reloadCollections,
    useChangePrivacy,
    usePutBack,
    useRemoveThing,
} from "../mutations";
import { NewsMark } from "../news/news-mark";
import { nameOfPerson } from "../person-here";
import type { Collection, PlacedThing } from "../queries";
import { MoveToSectionDialog } from "./section-dialogs";

const CollectionIcon = itemIcons.collection;

type ThingRowProps = {
    thing: PlacedThing;
    collection: Collection;
    /** Who does what. Undefined while it loads. */
    work: Work | undefined;
    /** The day where the user is. */
    today: string;
    isFirst: boolean;
    isLast: boolean;
    onMove: (placeId: string, steps: number) => void;
    onDrop: (placeId: string) => void;
    /** Only in a collection with steps. */
    renderStep?: (name: string) => React.ReactNode;
    /** It changed since the last visit. */
    isNew: boolean;
    /** Only in a gallery. Then it is a card, and it moves only with its menu. */
    card?: GalleryCard;
};

type GalleryCard = {
    /** Only for a file that is a picture. */
    picture?: Picture;
    onOpenPicture: () => void;
};

/** Why others do not get something that the owner wants to show. */
const reasons: Record<NonNullable<PlacedThing["hiddenBecause"]>, string> = {
    PROGRAM: "Hidden from others, because a program can harm a device.",
    BLOCKED: "Hidden from others, because VeryPlace blocked it.",
    DANGEROUS_WEBSITE:
        "Hidden from others, because Google warns about this website.",
    LINK_CLOSED: "Hidden from others, because its link does not work now.",
    NEW_ACCOUNT:
        "Hidden from others for now. A new account can show only 20 websites in a collection.",
};

/** One thing in a collection. A click on any place of the row opens it. */
export function ThingRow({
    thing,
    collection,
    work,
    today,
    isFirst,
    isLast,
    onMove,
    onDrop,
    renderStep,
    isNew,
    card,
}: ThingRowProps) {
    const { placeId, isPrivate, hiddenBecause, addedBy, addedByName } = thing;
    const addedByWhom = addedBy ? nameOfPerson(addedBy) : addedByName;
    const drag = useDragControls();
    const { kind, name, details, href, isWebsite } = describeThing(
        thing,
        collection.id,
        today,
        isMine(collection.access),
    );
    const mayMove = canEdit(collection.access);
    const mayEdit =
        mayMove || (canOnlyAdd(collection.access) && addedBy?.isMe === true);
    const isDone = thing.task?.isDone ?? false;
    const [isMissing, setIsMissing] = useState(false);
    const picture = isMissing ? undefined : card?.picture;

    function moveWithKeys(event: React.KeyboardEvent) {
        const steps = { ArrowUp: -1, ArrowDown: 1 }[event.key];

        if (steps) {
            // Otherwise the page scrolls.
            event.preventDefault();
            onMove(placeId, steps);
        }
    }

    const content = (
        <>
            {renderStep?.(name)}
            {thing.kind === "TASK" && mayEdit ? (
                <TaskBox taskId={thing.id} name={name} isDone={isDone} />
            ) : (
                !picture && (
                    <IconBox
                        icon={itemIcons[kind]}
                        tone={isDone ? "quiet" : "soft"}
                        // The number of the step needs the space on a phone.
                        className={cn(renderStep && "max-sm:hidden")}
                    />
                )
            )}

            <div className="min-w-0 flex-1 self-center">
                <div className="flex items-start gap-2">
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
                    {isNew && <NewsMark />}
                </div>

                {(details || addedByWhom) && (
                    <p className="flex flex-wrap gap-x-4 text-sm text-muted-foreground">
                        {details && (
                            <span
                                dir="auto"
                                className={cn(
                                    "max-w-full",
                                    card
                                        ? "line-clamp-5 wrap-anywhere"
                                        : "truncate",
                                )}
                            >
                                {details}
                            </span>
                        )}
                        {addedByWhom && (
                            <span className="max-w-full truncate">
                                Added by {addedByWhom}
                            </span>
                        )}
                    </p>
                )}

                {isPrivate && (
                    <p className="flex items-center gap-1.5 text-sm text-muted-foreground">
                        <LockIcon aria-hidden="true" className="size-3.5" />
                        Only you can see this
                    </p>
                )}

                {hiddenBecause && !isPrivate && (
                    <p className="flex items-start gap-1.5 text-sm text-pretty text-muted-foreground">
                        <EyeOffIcon
                            aria-hidden="true"
                            className="mt-0.75 size-3.5 shrink-0"
                        />
                        {reasons[hiddenBecause]}
                    </p>
                )}

                {work && (
                    <WorkOnThing
                        place={{ collectionId: collection.id }}
                        work={work}
                        placeId={placeId}
                        name={name}
                        today={today}
                    />
                )}
            </div>

            {mayMove && !card && (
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
            )}

            {mayEdit && (
                <ThingActions
                    thing={thing}
                    name={name}
                    collection={collection}
                    work={work}
                    isFirst={isFirst}
                    isLast={isLast}
                    onMove={onMove}
                />
            )}
        </>
    );

    if (card) {
        return (
            <li className={galleryCard(picture !== undefined)}>
                {picture && (
                    <CardPicture
                        picture={picture}
                        onOpen={card.onOpenPicture}
                        onMissing={() => setIsMissing(true)}
                    />
                )}
                <div className="relative flex flex-1 items-start gap-3 rounded-lg p-3">
                    {content}
                </div>
            </li>
        );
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
            {content}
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
    "thing" | "collection" | "work" | "isFirst" | "isLast" | "onMove"
> & { name: string };

function ThingActions({
    thing,
    name,
    collection,
    work,
    isFirst,
    isLast,
    onMove,
}: ThingActionsProps) {
    const { placeId, isPrivate } = thing;
    const { id: collectionId, sections, access } = collection;
    const isOwner = isMine(access);
    const bookmark = useEditBookmark();
    const workMenu = useWorkMenu(collectionId, work, {
        placeId,
        name,
        isTask: thing.kind === "TASK",
    });
    const [isAdding, setIsAdding] = useState(false);
    const [isMoving, setIsMoving] = useState(false);
    const privacy = useChangePrivacy();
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
            description: isOwner
                ? `“${name}” is not deleted.`
                : `${access.owner?.name} still has “${name}”.`,
            actionProps: {
                children: "Undo",
                onClick: () => putBack.mutateAsync(placeId).catch(showProblem),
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
                    {canEdit(access) && (
                        <>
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
                            {sections.length > 0 && (
                                <MenuItem onClick={() => setIsMoving(true)}>
                                    <ArrowUpDownIcon aria-hidden="true" />
                                    Move to section
                                </MenuItem>
                            )}

                            <MenuSeparator />
                        </>
                    )}

                    {workMenu.items}

                    {thing.kind === "BOOKMARK" && (
                        <MenuItem onClick={() => bookmark.editById(thing.id)}>
                            <PencilIcon aria-hidden="true" />
                            Edit
                        </MenuItem>
                    )}

                    {isOwner && (
                        <>
                            <MenuItem
                                onClick={() =>
                                    privacy.mutate(
                                        {
                                            collectionId,
                                            placeId,
                                            isPrivate: !isPrivate,
                                        },
                                        { onError: showProblem },
                                    )
                                }
                            >
                                {isPrivate ? (
                                    <EyeIcon aria-hidden="true" />
                                ) : (
                                    <LockIcon aria-hidden="true" />
                                )}
                                {isPrivate ? "Show to others" : "Keep private"}
                            </MenuItem>

                            <MenuItem onClick={() => setIsAdding(true)}>
                                <CollectionIcon aria-hidden="true" />
                                Add to collection
                            </MenuItem>
                        </>
                    )}
                    <MenuItem onClick={takeOut} disabled={remove.isPending}>
                        <CircleMinusIcon aria-hidden="true" />
                        Take out of this collection
                    </MenuItem>
                </MenuContent>
            </Menu>

            {workMenu.windows}
            {bookmark.dialog}
            <AddToCollectionDialog
                things={[thing]}
                isOpen={isAdding}
                onOpenChange={setIsAdding}
            />
            <MoveToSectionDialog
                collection={collection}
                thing={thing}
                isOpen={isMoving}
                onClose={() => setIsMoving(false)}
            />
        </div>
    );
}
