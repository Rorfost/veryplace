import { useState } from "react";
import { PlusIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import type { CollectionPlace } from "@/features/collections/collection-place";
import { useAddAnswer, type Vote } from "./queries";

export const MAX_ANSWER = 120;

type AddAnswerProps = { place: CollectionPlace; vote: Vote };

/** One more answer, from anybody who can vote. In a question about days, it is a day. */
export function AddAnswer({ place, vote }: AddAnswerProps) {
    const add = useAddAnswer(place, vote.id);
    const [text, setText] = useState("");
    const isAboutDays =
        vote.answers.length > 0 && vote.answers.every(({ day }) => day);

    function send(event: React.FormEvent) {
        event.preventDefault();

        if (text.trim() !== "" && !add.isPending) {
            add.mutate(isAboutDays ? { day: text } : { text: text.trim() }, {
                onSuccess: () => setText(""),
            });
        }
    }

    return (
        <form onSubmit={send} className="mt-2">
            <div className="flex gap-2">
                <Input
                    type={isAboutDays ? "date" : "text"}
                    aria-label={isAboutDays ? "Another day" : "Another answer"}
                    placeholder="Another answer"
                    autoComplete="off"
                    maxLength={isAboutDays ? undefined : MAX_ANSWER}
                    value={text}
                    onChange={({ target }) => setText(target.value)}
                    className="min-w-0 flex-1"
                />
                <Button
                    type="submit"
                    variant="outline"
                    loading={add.isPending}
                    disabled={text.trim() === ""}
                >
                    <PlusIcon aria-hidden="true" />
                    Add
                </Button>
            </div>
            {add.error && (
                <p role="alert" className="mt-1.5 text-sm text-error">
                    {add.error.message}
                </p>
            )}
        </form>
    );
}
