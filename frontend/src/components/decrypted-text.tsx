"use client";

import { useEffect, useState } from "react";

/* A small version of "DecryptedText" from React Bits (https://reactbits.dev, by David Haz). */

const CHARACTERS = "abcdefghijkmnopqrstuvwxyz23456789";
const MILLISECONDS_PER_STEP = 45;

/** Letters that change this many times, one after the other, before the right one stays. */
const STEPS_BEFORE_THE_FIRST = 6;

/**
 * Shows a text that comes out of random letters, from the first letter to the last. Use it for a
 * secret that the user just opened. Screen readers get the real text at once.
 */
export function DecryptedText({ text }: { text: string }) {
    const letters = Array.from(text);
    const [step, setStep] = useState(0);

    const shownLetters = step - STEPS_BEFORE_THE_FIRST;
    const isDone = shownLetters >= letters.length;

    useEffect(() => {
        if (isDone) {
            return;
        }

        const wantsLessMotion = window.matchMedia(
            "(prefers-reduced-motion: reduce)",
        ).matches;

        const timer = setTimeout(
            () =>
                setStep((current) =>
                    wantsLessMotion
                        ? STEPS_BEFORE_THE_FIRST + letters.length
                        : current + 1,
                ),
            wantsLessMotion ? 0 : MILLISECONDS_PER_STEP,
        );

        return () => clearTimeout(timer);
    }, [step, isDone, letters.length]);

    return (
        <>
            <span className="sr-only">{text}</span>

            <span aria-hidden="true">
                {letters.map((letter, index) => (
                    <span key={index} className="relative inline-block">
                        {index < shownLetters ? (
                            letter
                        ) : (
                            <>
                                {/* Keeps the width of the real letter, so nothing jumps. */}
                                <span className="invisible">{letter}</span>
                                <span className="absolute inset-0 text-center text-muted-foreground">
                                    {pickCharacter(index, step)}
                                </span>
                            </>
                        )}
                    </span>
                ))}
            </span>
        </>
    );
}

/** Looks random, but the server and the browser always pick the same one. */
function pickCharacter(index: number, step: number) {
    return CHARACTERS[(index * 7 + step * 11 + 3) % CHARACTERS.length];
}
