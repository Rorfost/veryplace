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
import { IconBox } from "@/components/icon-box";
import { itemIcons } from "@/components/item-kinds";
import { itemNames } from "../item-names";
import { MarkedText } from "../marked-text";
import { findItems, type SampleItem } from "../sample-data";
import { useTypedExample } from "./use-typed-example";

const EXAMPLE_WORDS = ["photo", "rent", "mum", "podcast"];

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
        <div className="min-w-0">
            <label
                ref={field}
                className="flex h-18 items-center gap-4 rounded-xl border-2 border-input bg-card px-5 font-display text-2xl font-bold tracking-tight transition-colors focus-within:border-mark motion-reduce:transition-none sm:h-20 sm:gap-5 sm:px-6 sm:text-3xl"
            >
                <SearchIcon
                    aria-hidden="true"
                    className="size-6 shrink-0 text-muted-foreground sm:size-7"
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
                    className="h-full w-full min-w-0 bg-transparent caret-mark outline-none placeholder:text-muted-foreground"
                />
            </label>

            <div className="mt-4 flex flex-wrap items-center gap-x-1 gap-y-1 text-muted-foreground">
                <span className="mr-1">Try</span>
                {EXAMPLE_WORDS.map((word) => (
                    <button
                        key={word}
                        type="button"
                        onClick={() => search(word)}
                        className="min-h-11 cursor-pointer rounded-lg px-3 font-medium text-foreground transition-colors hover:bg-muted focus-visible:outline-2 focus-visible:outline-ring motion-reduce:transition-none"
                    >
                        {word}
                    </button>
                ))}

                {/* Screen readers must not read this out while we type the example. */}
                <p
                    aria-live={hasOwnText ? "polite" : "off"}
                    className="min-h-6 max-sm:w-full sm:ml-auto"
                >
                    {describeResults(text, found.length)}
                </p>
            </div>

            <LazyMotion features={domMax} strict>
                <MotionConfig
                    reducedMotion="user"
                    transition={{ duration: 0.35, ease: [0.22, 1, 0.36, 1] }}
                >
                    <ul className="relative mt-6 min-h-105 text-lg sm:min-h-86">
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
    return (
        <m.li
            ref={ref}
            layout="position"
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, transition: { duration: 0.12 } }}
            className="grid min-h-17 w-full grid-cols-[2.5rem_minmax(0,1fr)] items-center gap-x-4 border-t py-3 sm:grid-cols-[2.5rem_minmax(0,1fr)_auto]"
        >
            <IconBox
                icon={itemIcons[item.kind]}
                className="max-sm:row-span-2"
            />
            <span className="truncate font-medium">
                <span className="sr-only">{itemNames[item.kind]}: </span>
                <MarkedText text={item.title} search={search} />
            </span>
            <span className="text-base text-muted-foreground max-sm:col-start-2">
                {item.detail}
            </span>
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
