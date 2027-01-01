"use client";

import { useEffect, useState } from "react";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { Textarea } from "@/components/ui/textarea";
import { CodeBox } from "../api/code-box";
import { type TextTool, textTools } from "./text-tools";

const options = Object.entries(textTools).map(([value, { label }]) => ({
    value: value as TextTool,
    label,
}));

type Result = { text: string } | { problem: string };

export function TextToolBox() {
    const [tool, setTool] = useState<TextTool>("json");
    const [text, setText] = useState('{"name":"VeryPlace","isOpen":true}');
    const [result, setResult] = useState<Result>({ text: "" });

    useEffect(() => {
        let isOld = false;

        // A tool can throw at once or later, and both end up here.
        Promise.resolve(text)
            .then(textTools[tool].run)
            .then((text) => ({ text }))
            .catch(() => ({ problem: "This text does not fit." }))
            .then((result) => !isOld && setResult(result));

        return () => {
            isOld = true;
        };
    }, [text, tool]);

    return (
        <div className="flex flex-col gap-3">
            <ChoiceGroup
                aria-label="What to do with the text"
                options={options}
                value={tool}
                onValueChange={setTool}
            />
            <Textarea
                aria-label="Your text"
                value={text}
                spellCheck={false}
                autoComplete="off"
                className="font-mono text-sm"
                onChange={({ target }) => setText(target.value)}
            />
            {text !== "" &&
                ("problem" in result ? (
                    <p role="status" className="font-medium text-error">
                        {result.problem}
                    </p>
                ) : (
                    <CodeBox code={result.text} label="Copy the result" />
                ))}
        </div>
    );
}
