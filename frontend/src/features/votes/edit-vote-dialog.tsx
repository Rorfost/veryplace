import { useState } from "react";
import { XIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { toLocalInput } from "@/lib/local-input";
import { AddAnswer } from "./add-answer";
import { nameOfAnswer } from "./ballot";
import { useManageVote, type Vote } from "./queries";
import {
    MAX_QUESTION,
    type RulesInForm,
    toRules,
    VoteRulesFields,
} from "./vote-rules-fields";

type EditVoteDialogProps = {
    collectionId: string;
    vote: Vote;
    isOpen: boolean;
    onClose: () => void;
};

/** Changes an open vote. What people can choose stays, or nobody would know what the votes mean. */
export function EditVoteDialog({
    isOpen,
    onClose,
    ...props
}: EditVoteDialogProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>Edit vote</DialogTitle>
                </DialogHeader>
                <EditForm {...props} onClose={onClose} />
            </DialogContent>
        </Dialog>
    );
}

type EditFormProps = Omit<EditVoteDialogProps, "isOpen">;

function EditForm({ collectionId, vote, onClose }: EditFormProps) {
    const { changeRules, removeAnswer } = useManageVote(collectionId, vote.id);
    const [rules, setRules] = useState<RulesInForm>({
        question: vote.question,
        endsAt: vote.endsAt ? toLocalInput(vote.endsAt) : "",
        showsNames: vote.showsNames,
        showsResult: vote.showsResult,
        visitorsSeeResult: vote.visitorsSeeResult,
        onlyPeople: vote.onlyPeople,
        peopleAddAnswers: vote.peopleAddAnswers,
    });

    return (
        <div className="flex flex-col gap-5">
            {changeRules.error && (
                <Alert variant="error">{changeRules.error.message}</Alert>
            )}

            <Field>
                <FieldLabel>Question</FieldLabel>
                <Input
                    dir="auto"
                    autoComplete="off"
                    maxLength={MAX_QUESTION}
                    value={rules.question}
                    onChange={({ target }) =>
                        setRules({ ...rules, question: target.value })
                    }
                />
            </Field>

            {vote.about === "ANSWERS" && (
                <div>
                    <h3 className="font-medium">Answers</h3>
                    <ul className="mt-1 flex flex-col">
                        {vote.answers.map((answer) => (
                            <li
                                key={answer.id}
                                className="flex min-h-control items-center gap-2"
                            >
                                <span
                                    dir="auto"
                                    className="min-w-0 flex-1 wrap-anywhere"
                                >
                                    {nameOfAnswer(answer)}
                                </span>
                                <Button
                                    variant="ghost"
                                    size="icon"
                                    aria-label={`Delete the answer ${nameOfAnswer(answer)}`}
                                    title="Delete, with its votes"
                                    disabled={removeAnswer.isPending}
                                    onClick={() =>
                                        removeAnswer.mutate(answer.id, {
                                            onError: showProblem,
                                        })
                                    }
                                    className="-mr-2 text-muted-foreground"
                                >
                                    <XIcon aria-hidden="true" />
                                </Button>
                            </li>
                        ))}
                    </ul>
                    <AddAnswer place={{ collectionId }} vote={vote} />
                </div>
            )}

            <VoteRulesFields
                rules={rules}
                onChange={setRules}
                isAboutThings={vote.about === "THINGS"}
            />

            <DialogFooter>
                <Button variant="outline" onClick={onClose}>
                    Cancel
                </Button>
                <Button
                    loading={changeRules.isPending}
                    disabled={rules.question.trim() === ""}
                    onClick={() =>
                        changeRules.mutate(toRules(rules), {
                            onSuccess: onClose,
                        })
                    }
                >
                    Save changes
                </Button>
            </DialogFooter>
        </div>
    );
}
