import { useState } from "react";
import {
    CircleStopIcon,
    EllipsisIcon,
    PencilIcon,
    RotateCcwIcon,
    StarIcon,
    Trash2Icon,
} from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { DecideDialog } from "./decide-dialog";
import { EditVoteDialog } from "./edit-vote-dialog";
import { useManageVote, type Vote } from "./queries";

type VoteMenuProps = { collectionId: string; vote: Vote };

/** For the person who started the vote, and for the owner of the collection. */
export function VoteMenu({ collectionId, vote }: VoteMenuProps) {
    const { end, reopen, remove, restore } = useManageVote(
        collectionId,
        vote.id,
    );
    const [isDeciding, setIsDeciding] = useState(false);
    const [isEditing, setIsEditing] = useState(false);

    async function deleteVote() {
        try {
            await remove.mutateAsync();
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        toast.add({
            type: "success",
            title: "Vote deleted",
            actionProps: {
                children: "Undo",
                onClick: () => restore.mutateAsync().catch(showProblem),
            },
        });
    }

    return (
        <>
            <Menu>
                <MenuTrigger
                    aria-label={`More for the vote ${vote.question}`}
                    title="More"
                    render={
                        <Button
                            variant="ghost"
                            size="icon"
                            className="-mt-1 -mr-2 shrink-0 text-muted-foreground"
                        />
                    }
                >
                    <EllipsisIcon aria-hidden="true" />
                </MenuTrigger>

                <MenuContent align="end">
                    {vote.answers.length > 0 && (
                        <MenuItem onClick={() => setIsDeciding(true)}>
                            <StarIcon aria-hidden="true" />
                            {vote.chosenId ? "Decide again" : "Decide"}
                        </MenuItem>
                    )}
                    {!vote.isEnded && (
                        <>
                            <MenuItem onClick={() => setIsEditing(true)}>
                                <PencilIcon aria-hidden="true" />
                                Edit
                            </MenuItem>
                            <MenuItem
                                disabled={end.isPending}
                                onClick={() =>
                                    end.mutate(undefined, {
                                        onError: showProblem,
                                    })
                                }
                            >
                                <CircleStopIcon aria-hidden="true" />
                                End now
                            </MenuItem>
                        </>
                    )}
                    {/* Without names, only the numbers are left, so nobody could change a vote. */}
                    {vote.isEnded && vote.showsNames && (
                        <MenuItem
                            disabled={reopen.isPending}
                            onClick={() =>
                                reopen.mutate(undefined, {
                                    onError: showProblem,
                                })
                            }
                        >
                            <RotateCcwIcon aria-hidden="true" />
                            Open again
                        </MenuItem>
                    )}
                    <MenuItem
                        disabled={remove.isPending}
                        onClick={() => void deleteVote()}
                    >
                        <Trash2Icon aria-hidden="true" />
                        Delete
                    </MenuItem>
                </MenuContent>
            </Menu>

            <DecideDialog
                collectionId={collectionId}
                vote={vote}
                isOpen={isDeciding}
                onClose={() => setIsDeciding(false)}
            />
            <EditVoteDialog
                collectionId={collectionId}
                vote={vote}
                isOpen={isEditing}
                onClose={() => setIsEditing(false)}
            />
        </>
    );
}
