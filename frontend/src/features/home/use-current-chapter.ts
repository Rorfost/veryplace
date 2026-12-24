import { useEffect, useState } from "react";
import { chapters, type ChapterId } from "./chapters";

/** A line a little above the middle of the screen. The chapter that touches it is the current one. */
const READING_LINE = "-45% 0px -55% 0px";

export function useCurrentChapter() {
    const [current, setCurrent] = useState<ChapterId>();

    useEffect(() => {
        const observer = new IntersectionObserver(
            (entries) => {
                for (const { target, isIntersecting } of entries) {
                    const id = target.id as ChapterId;

                    setCurrent((previous) => {
                        if (isIntersecting) {
                            return id;
                        }

                        return previous === id ? undefined : previous;
                    });
                }
            },
            { rootMargin: READING_LINE },
        );

        for (const { id } of chapters) {
            const section = document.getElementById(id);

            if (section) {
                observer.observe(section);
            }
        }

        return () => observer.disconnect();
    }, []);

    return current;
}
