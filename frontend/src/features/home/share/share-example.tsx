"use client";

import { useState } from "react";
import { cn } from "cn";
import { Reveal } from "../reveal";
import { revealDelay } from "../reveal-delay";
import { RecipientView } from "./recipient-view";
import {
    firstRules,
    ruleTexts,
    toLinkName,
    type ShareRules,
} from "./share-rules";

/** The rules of a link on one side, and what they mean for the person who gets it on the other. */
export function ShareExample() {
    const [name, setName] = useState("goa-wifi");
    const [rules, setRules] = useState(firstRules);
    const [isOpened, setIsOpened] = useState(false);

    function toggle(rule: keyof ShareRules) {
        setRules((current) => ({ ...current, [rule]: !current[rule] }));
        setIsOpened(false);
    }

    return (
        <Reveal className="grid md:min-h-[min(46cqw,43.75rem)] md:grid-cols-2">
            <div
                data-block="mist"
                className="reveal-unfold flex flex-col p-[clamp(1.5rem,4cqw,4.5rem)]"
            >
                <p className="pb-6.5 font-semibold">You</p>

                <div className="m-auto w-full max-w-117.5">
                    <label className="mb-2.5 flex items-baseline border-b-2 border-current pb-[0.1em] font-display text-[clamp(1.875rem,3.3cqw,3.5rem)] leading-[1.1] font-bold tracking-[-0.03em] focus-within:border-highlight">
                        <span aria-hidden="true">/</span>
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
                            className="w-full min-w-0 bg-transparent outline-none"
                        />
                    </label>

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

            <div
                data-block="sky"
                style={revealDelay(1)}
                className="reveal-unfold flex flex-col p-[clamp(1.5rem,4cqw,4.5rem)]"
            >
                <p className="pb-6.5 font-semibold">
                    The person with your link
                </p>

                <RecipientView
                    name={name || "link"}
                    rules={rules}
                    isOpened={isOpened}
                    onOpen={() => setIsOpened(true)}
                />
            </div>
        </Reveal>
    );
}

type RuleSwitchProps = {
    title: string;
    detail: string;
    isOn: boolean;
    onClick: () => void;
};

/** The ball is Coral when the rule is on. */
function RuleSwitch({ title, detail, isOn, onClick }: RuleSwitchProps) {
    return (
        <button
            type="button"
            role="switch"
            aria-checked={isOn}
            onClick={onClick}
            className="flex w-full cursor-pointer items-center justify-between gap-4 border-b border-current/20 py-3.75 text-left text-lg leading-normal font-medium focus-visible:outline-2"
        >
            <span>
                {title}
                <span className="block text-sm font-normal text-current/75">
                    {detail}
                </span>
            </span>

            <span
                aria-hidden="true"
                className={cn(
                    "h-7.5 w-13 shrink-0 rounded-full border-2 p-0.75 transition-colors duration-250 motion-reduce:transition-none",
                    isOn ? "border-brand bg-brand" : "border-current",
                )}
            >
                <span
                    className={cn(
                        "block size-5 rounded-full transition-[translate,background-color] duration-350 ease-settle motion-reduce:transition-none",
                        isOn ? "translate-x-5.5 bg-highlight" : "bg-current",
                    )}
                />
            </span>
        </button>
    );
}
