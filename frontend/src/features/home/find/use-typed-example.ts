import { useEffect, useRef, type RefObject } from "react";

const MILLISECONDS_BEFORE_TYPING = 500;
const MILLISECONDS_PER_LETTER = 150;

/**
 * Types a word, letter by letter, when the user sees the element for the first time. Call the
 * returned function when the user does something, so our letters never mix with theirs.
 */
export function useTypedExample(
    area: RefObject<HTMLElement | null>,
    word: string,
    onType: (text: string) => void,
) {
    const stop = useRef(() => {});
    const isOver = useRef(false);

    useEffect(() => {
        const element = area.current;

        // Next.js keeps this page when the user opens another one, and starts it again later.
        if (!element || isOver.current) {
            return;
        }

        let timer: ReturnType<typeof setTimeout>;

        function typeFrom(length: number) {
            onType(word.slice(0, length));

            if (length < word.length) {
                timer = setTimeout(
                    () => typeFrom(length + 1),
                    MILLISECONDS_PER_LETTER,
                );
            } else {
                isOver.current = true;
            }
        }

        const observer = new IntersectionObserver(
            ([entry]) => {
                if (!entry.isIntersecting) {
                    return;
                }

                observer.disconnect();

                const wantsLessMotion = window.matchMedia(
                    "(prefers-reduced-motion: reduce)",
                ).matches;

                timer = setTimeout(
                    () => typeFrom(wantsLessMotion ? word.length : 1),
                    MILLISECONDS_BEFORE_TYPING,
                );
            },
            { threshold: 0.6 },
        );

        observer.observe(element);

        stop.current = () => {
            observer.disconnect();
            clearTimeout(timer);
        };

        return () => stop.current();
    }, [area, word, onType]);

    return () => {
        isOver.current = true;
        stop.current();
    };
}
