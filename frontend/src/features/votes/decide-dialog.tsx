import { useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { CircleCheckIcon, CircleMinusIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { toast } from "@/components/ui/toast";
import { reloadCollections } from "@/features/collections/mutations";
import { useAddTask } from "@/features/tasks/mutations";
import { api } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { countOf } from "@/lib/count-of";
import { inOrder, nameOfAnswer } from "./ballot";
import { type Answer, useManageVote, type Vote } from "./queries";

type DecideDialogProps = {
    collectionId: string;
    vote: Vote;
    isOpen: boolean;
    onClose: () => void;
};

/** The person chooses what counts, and it does not have to be the answer with the most votes. */
export function DecideDialog({ isOpen, onClose, ...props }: DecideDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="max-w-lg">
                <Decide {...props} onClose={onClose} />
            </DialogContent>
        </Dialog>
    );
}

type DecideProps = Omit<DecideDialogProps, "isOpen">;

function Decide({ collectionId, vote, onClose }: DecideProps) {
    const { choose, end } = useManageVote(collectionId, vote.id);
    const error = choose.error ?? end.error;
    const [chosen, setChosen] = useState<Answer>();

    async function decide(answer: Answer) {
        try {
            if (!vote.isEnded) {
                await end.mutateAsync();
            }

            await choose.mutateAsync(answer.id);
            setChosen(answer);
        } catch {
            // The window shows the problem.
        }
    }

    if (chosen) {
        return (
            <WhatNext
                collectionId={collectionId}
                vote={vote}
                chosen={chosen}
                onClose={onClose}
            />
        );
    }

    return (
        <>
            <DialogHeader>
                <DialogTitle>What do you decide?</DialogTitle>
                <DialogDescription>
                    It goes to the top for everybody, and the vote ends.
                </DialogDescription>
            </DialogHeader>

            {error && <Alert variant="error">{error.message}</Alert>}

            <ul className="-mx-2 flex flex-col">
                {inOrder({ ...vote, isEnded: true }).map((answer) => (
                    <li key={answer.id}>
                        <button
                            type="button"
                            disabled={choose.isPending || end.isPending}
                            onClick={() => void decide(answer)}
                            className="flex min-h-12 w-full cursor-pointer items-center gap-3 rounded-lg px-2 py-2 text-left hover:bg-muted focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring disabled:cursor-wait"
                        >
                            <span
                                dir="auto"
                                className="min-w-0 flex-1 font-medium wrap-anywhere"
                            >
                                {nameOfAnswer(answer)}
                            </span>
                            {answer.result && (
                                <span className="shrink-0 text-sm text-muted-foreground tabular-nums">
                                    {countOf(
                                        answer.result.yes,
                                        vote.way === "YES_MAYBE_NO"
                                            ? "yes"
                                            : "vote",
                                        vote.way === "YES_MAYBE_NO"
                                            ? "yes"
                                            : undefined,
                                    )}
                                </span>
                            )}
                        </button>
                    </li>
                ))}
            </ul>
        </>
    );
}

type WhatNextProps = DecideProps & { chosen: Answer };

/** After a decision, there is often something to do. Each is one click, and nothing happens by itself. */
function WhatNext({ collectionId, vote, chosen, onClose }: WhatNextProps) {
    const queryClient = useQueryClient();
    const createTask = useAddTask();
    const [isTakingOut, setIsTakingOut] = useState(false);
    const name = nameOfAnswer(chosen);
    const others =
        vote.about === "THINGS"
            ? vote.answers.filter(({ id }) => id !== chosen.id)
            : [];

    async function makeTask() {
        try {
            await createTask.mutateAsync({
                title: chosen.day ? vote.question : name,
                due: chosen.day ? { date: chosen.day, time: null } : null,
                priority: "NONE",
                tagIds: [],
                collectionId,
            });
        } catch (error) {
            showProblem(error as Error);
            return;
        }

        toast.add({
            type: "success",
            title: "A task for it is in this collection",
        });
        onClose();
    }

    const change = (action: "remove" | "restore") =>
        Promise.allSettled(
            others.map(({ id: placeId }) => {
                const path = withIds(
                    "/collections/{collectionId}/things/{placeId}",
                    { collectionId, placeId },
                );

                return action === "remove"
                    ? api.delete(path)
                    : api.post(
                          withIds(
                              "/collections/{collectionId}/things/{placeId}/put-back",
                              { collectionId, placeId },
                          ),
                      );
            }),
        ).finally(() => reloadCollections(queryClient));

    async function takeOthersOut() {
        setIsTakingOut(true);
        const results = await change("remove");
        setIsTakingOut(false);
        const failed = results.filter(({ status }) => status === "rejected");

        toast.add({
            type: failed.length > 0 ? "error" : "success",
            title:
                failed.length > 0
                    ? `${countOf(failed.length, "thing")} could not be taken out`
                    : "Only the decision is left",
            description: "The others are not deleted.",
            actionProps: {
                children: "Undo",
                onClick: () => void change("restore"),
            },
        });
        onClose();
    }

    return (
        <>
            <DialogHeader>
                <DialogTitle className="wrap-anywhere">
                    Decided: {name}
                </DialogTitle>
                <DialogDescription>
                    Everybody sees it at the top of the vote now.
                </DialogDescription>
            </DialogHeader>

            <div className="flex flex-col items-start gap-3">
                <Button
                    variant="outline"
                    loading={createTask.isPending}
                    onClick={() => void makeTask()}
                >
                    <CircleCheckIcon aria-hidden="true" />
                    Make a task for it
                </Button>
                {others.length > 0 && (
                    <Button
                        variant="outline"
                        loading={isTakingOut}
                        onClick={() => void takeOthersOut()}
                    >
                        <CircleMinusIcon aria-hidden="true" />
                        Take the {countOf(others.length, "other")} out
                    </Button>
                )}
            </div>

            <DialogFooter>
                <Button variant="ghost" onClick={onClose}>
                    Close
                </Button>
            </DialogFooter>
        </>
    );
}
