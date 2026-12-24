"use client";

import { useState } from "react";
import { cn } from "cn";
import { CheckCircle } from "../check-circle";

const tasks = [
    { title: "Pay the rent", when: "Today" },
    { title: "Pack for Goa", when: "Friday" },
    { title: "Order the cake for Mum", when: "In 2 weeks" },
];

/** Three tasks that the user can check, and how many are left. */
export function TasksExample() {
    const [doneTitles, setDoneTitles] = useState<string[]>([]);
    const left = tasks.length - doneTitles.length;

    function toggle(title: string) {
        setDoneTitles((titles) =>
            titles.includes(title)
                ? titles.filter((other) => other !== title)
                : [...titles, title],
        );
    }

    return (
        <>
            <p
                aria-live="polite"
                className="absolute top-[clamp(1.375rem,2.6cqw,2.75rem)] right-[clamp(1.375rem,2.6cqw,2.75rem)] font-display text-[clamp(1.625rem,2.5cqw,2.625rem)] leading-[1.05] font-bold tracking-[-0.03em] tabular-nums"
            >
                {left > 0 ? `${left} left` : "All done"}
            </p>

            <ul className="mt-auto pt-8 lg:pt-4">
                {tasks.map(({ title, when }) => {
                    const isDone = doneTitles.includes(title);

                    return (
                        <li key={title} className="border-t border-current/20">
                            <button
                                type="button"
                                aria-pressed={isDone}
                                onClick={() => toggle(title)}
                                className="flex min-h-11 w-full cursor-pointer items-center gap-[0.65em] py-[0.3em] text-left text-[clamp(1.125rem,1.75cqw,1.8125rem)] font-medium focus-visible:outline-2"
                            >
                                <CheckCircle
                                    isChecked={isDone}
                                    className={cn(
                                        "size-[1em] border-2",
                                        isDone
                                            ? "border-highlight bg-highlight text-highlight-foreground"
                                            : "border-current",
                                    )}
                                />
                                <span
                                    className={cn(
                                        "truncate",
                                        isDone && "line-through opacity-60",
                                    )}
                                >
                                    {title}
                                </span>
                                <span className="ml-auto text-[max(0.62em,0.875rem)] whitespace-nowrap opacity-80">
                                    {when}
                                </span>
                            </button>
                        </li>
                    );
                })}
            </ul>
        </>
    );
}
