import { useState } from "react";
import { itemIcons } from "@/components/item-kinds";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { itemNames } from "../item-names";
import { type SaveKind, saveKinds, toTitle } from "./save-kinds";

type SaveFormProps = { onSave: (kind: SaveKind, title: string) => void };

/** Choose what it is, write it, save it. After that, the next kind is ready. */
export function SaveForm({ onSave }: SaveFormProps) {
    // The note is already in its place, so the example starts with a task.
    const [index, setIndex] = useState(1);
    const [text, setText] = useState(saveKinds[1].example);
    const [message, setMessage] = useState("");

    const { kind, label } = saveKinds[index];

    function choose(newIndex: number) {
        setIndex(newIndex);
        setText(saveKinds[newIndex].example);
    }

    function save(event: React.SubmitEvent) {
        event.preventDefault();

        const title = toTitle(kind, text.trim());

        if (title === "") {
            return;
        }

        onSave(kind, title);
        setMessage(`${itemNames[kind]} saved`);
        choose((index + 1) % saveKinds.length);
    }

    return (
        <form onSubmit={save} className="rounded-xl border bg-card p-4 sm:p-6">
            {/* On a phone, "Bookmark" needs more space than the others. */}
            <fieldset className="flex gap-1 rounded-lg bg-muted p-1 sm:grid sm:grid-cols-4">
                <legend className="sr-only">Kind of thing</legend>

                {saveKinds.map((other, otherIndex) => {
                    const Icon = itemIcons[other.kind];

                    return (
                        <label
                            key={other.kind}
                            className="flex min-h-11 flex-auto cursor-pointer items-center justify-center gap-2 rounded-md px-1 text-sm font-medium text-muted-foreground outline-offset-2 outline-ring transition-colors hover:text-foreground has-checked:bg-soft has-checked:text-soft-foreground has-focus-visible:outline-2 motion-reduce:transition-none sm:text-base"
                        >
                            <input
                                type="radio"
                                name="example-kind"
                                checked={otherIndex === index}
                                onChange={() => choose(otherIndex)}
                                className="sr-only"
                            />
                            <Icon
                                aria-hidden="true"
                                className="size-5 max-sm:hidden"
                            />
                            {itemNames[other.kind]}
                        </label>
                    );
                })}
            </fieldset>

            <label className="mt-5 block font-medium">
                {label}
                <Input
                    autoComplete="off"
                    spellCheck={false}
                    maxLength={60}
                    value={text}
                    onChange={(event) => setText(event.target.value)}
                    className="mt-2 font-normal"
                />
            </label>

            <div className="mt-5 flex items-center justify-between gap-4">
                <p aria-live="polite" className="text-sm text-muted-foreground">
                    {message || "Try it. Nothing leaves this page."}
                </p>
                <Button type="submit">Save</Button>
            </div>
        </form>
    );
}
