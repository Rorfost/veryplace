"use client";

import { useRef, useState } from "react";
import { SearchIcon } from "lucide-react";
import {
    AnimatePresence,
    domMax,
    LazyMotion,
    MotionConfig,
} from "motion/react";
import * as m from "motion/react-m";
import { itemIcons, itemNames } from "../item-icon";
import { MarkedText } from "../marked-text";
import { findItems, type SampleItem } from "../sample-data";
import { useTypedExample } from "./use-typed-example";

const EXAMPLE_WORDS = ["goa", "rent", "mum", "passport"];

/** More would make the page jump while the user types. */
const MAX_RESULTS = 5;

/** A working search through the example things. It types the first word by itself. */
export function SearchExample() {
    const field = useRef<HTMLLabelElement>(null);
    const [text, setText] = useState("");
    const [hasOwnText, setHasOwnText] = useState(false);
    const stopTyping = useTypedExample(field, EXAMPLE_WORDS[0], setText);

    const found = findItems(text);

    function search(newText: string) {
        stopTyping();
        setHasOwnText(true);
        setText(newText);
    }

    return (
        <div className="px-5 sm:px-6 lg:px-10">
            <label
                ref={field}
                className="flex items-center gap-[0.22em] border-b-3 border-current font-display text-[clamp(3.25rem,9.4cqw,11.875rem)] leading-[1.1] font-bold tracking-[-0.04em] focus-within:border-highlight"
            >
                <SearchIcon
                    aria-hidden="true"
                    strokeWidth={2.4}
                    className="size-[0.62em] shrink-0"
                />
                <input
                    type="text"
                    aria-label="Try the search with example data"
                    placeholder="Type a word"
                    autoComplete="off"
                    spellCheck={false}
                    maxLength={24}
                    value={text}
                    onChange={(event) => search(event.target.value)}
                    className="w-full min-w-0 bg-transparent pt-[0.02em] pb-[0.1em] caret-highlight outline-none placeholder:text-current/40"
                />
            </label>

            <div className="mt-4.5 flex flex-wrap items-center gap-x-1.5 gap-y-1">
                <span>Try</span>
                {EXAMPLE_WORDS.map((word) => (
                    <button
                        key={word}
                        type="button"
                        onClick={() => search(word)}
                        className="min-h-11 cursor-pointer rounded-sm px-2.5 font-semibold underline decoration-1 underline-offset-5 hover:decoration-3 focus-visible:outline-2"
                    >
                        {word}
                    </button>
                ))}

                {/* Screen readers must not read this out while we type the example. */}
                <p
                    aria-live={hasOwnText ? "polite" : "off"}
                    className="min-h-6 max-sm:-order-1 max-sm:w-full sm:ml-auto"
                >
                    {describeResults(text, found.length)}
                </p>
            </div>

            <LazyMotion features={domMax} strict>
                <MotionConfig
                    reducedMotion="user"
                    transition={{ duration: 0.35, ease: [0.22, 1, 0.36, 1] }}
                >
                    <ul className="relative mt-4.5 min-h-[24em] text-[clamp(1.0625rem,1.6cqw,1.625rem)] sm:min-h-[21.5em]">
                        <AnimatePresence initial={false} mode="popLayout">
                            {found.slice(0, MAX_RESULTS).map((item) => (
                                <Result
                                    key={item.title}
                                    item={item}
                                    search={text}
                                />
                            ))}
                        </AnimatePresence>
                    </ul>
                </MotionConfig>
            </LazyMotion>
        </div>
    );
}

/** Rows that stay move to their new place, so the user sees what a letter changed. */
function Result({
    ref,
    item,
    search,
}: {
    ref?: React.Ref<HTMLLIElement>;
    item: SampleItem;
    search: string;
}) {
    const Icon = itemIcons[item.kind];

    return (
        <m.li
            ref={ref}
            layout="position"
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, transition: { duration: 0.12 } }}
            className="grid w-full grid-cols-[1.6em_1fr] items-center gap-x-[0.8em] gap-y-[0.1em] border-t border-current/25 py-[0.62em] sm:grid-cols-[1.6em_7em_1fr_auto]"
        >
            <Icon aria-hidden="true" className="size-[1.15em]" />
            <span className="opacity-85 max-sm:sr-only">
                {itemNames[item.kind]}
            </span>
            <span className="font-semibold">
                <MarkedText text={item.title} search={search} />
            </span>
            <span className="opacity-85 max-sm:col-start-2">{item.detail}</span>
        </m.li>
    );
}

function describeResults(text: string, count: number) {
    if (text.trim() === "") {
        return "";
    }

    if (count === 0) {
        return "Nothing found. Try a shorter word.";
    }

    if (count > MAX_RESULTS) {
        return `First ${MAX_RESULTS} of ${count} results`;
    }

    return count === 1 ? "1 result" : `${count} results`;
}
