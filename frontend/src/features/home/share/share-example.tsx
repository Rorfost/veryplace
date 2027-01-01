"use client";

import { useState } from "react";
import { LinkIcon } from "lucide-react";
import { Leaf, Shelf } from "@/components/leaf";
import { SwitchMark } from "@/components/ui/switch-mark";
import { RecipientView } from "./recipient-view";
import {
    firstRules,
    ruleTexts,
    toLinkName,
    type ShareRules,
} from "./share-rules";

/** The rules of a link on one side, and what they mean for the person who gets it on the other. */
export function ShareExample() {
    const [name, setName] = useState("studio-wifi");
    const [rules, setRules] = useState(firstRules);
    const [isOpened, setIsOpened] = useState(false);

    function toggle(rule: keyof ShareRules) {
        setRules((current) => ({ ...current, [rule]: !current[rule] }));
        setIsOpened(false);
    }

    return (
        <div className="mt-14 grid items-center gap-y-6 lg:mt-18 lg:grid-cols-[minmax(0,1fr)_11rem_minmax(0,1fr)]">
            <div className="rounded-xl border bg-card p-5 sm:p-8">
                <p className="text-muted-foreground">You decide</p>

                <label className="mt-2 flex items-baseline rounded-sm font-display text-3xl font-bold tracking-tight outline-offset-4 outline-ring has-focus-visible:outline-2">
                    <span aria-hidden="true" className="text-muted-foreground">
                        /
                    </span>
                    <input
                        type="text"
                        aria-label="Name of the example link"
                        autoComplete="off"
                        spellCheck={false}
                        maxLength={16}
                        value={name}
                        onChange={(event) =>
                            setName(toLinkName(event.target.value))
                        }
                        className="min-h-11 w-full min-w-0 bg-transparent outline-none"
                    />
                </label>

                <div className="mt-4">
                    {ruleTexts.map(({ rule, title, detail }) => (
                        <RuleSwitch
                            key={rule}
                            title={title}
                            detail={detail}
                            isOn={rules[rule]}
                            onClick={() => toggle(rule)}
                        />
                    ))}
                </div>
            </div>

            {/* The link between the two. When it is turned off, its leaf goes down. */}
            <Shelf className="justify-center max-lg:mx-auto max-lg:w-3/4">
                <Leaf position={rules.isOn ? "up" : "low"}>
                    <LinkIcon />
                </Leaf>
            </Shelf>

            <RecipientView
                name={name || "link"}
                rules={rules}
                isOpened={isOpened}
                onOpen={() => setIsOpened(true)}
            />
        </div>
    );
}

type RuleSwitchProps = {
    title: string;
    detail: string;
    isOn: boolean;
    onClick: () => void;
};

function RuleSwitch({ title, detail, isOn, onClick }: RuleSwitchProps) {
    return (
        <button
            type="button"
            role="switch"
            aria-checked={isOn}
            onClick={onClick}
            className="flex w-full cursor-pointer items-center justify-between gap-4 border-t py-4 text-left text-lg leading-snug font-medium outline-ring focus-visible:outline-2"
        >
            <span>
                {title}
                <span className="block text-base font-normal text-muted-foreground">
                    {detail}
                </span>
            </span>

            <SwitchMark isOn={isOn} />
        </button>
    );
}
