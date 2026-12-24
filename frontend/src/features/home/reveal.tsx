"use client";

import { useEffect, useRef } from "react";

/** A part comes in when it is this far above the bottom of the screen. */
const VISIBLE_AREA = "0px 0px -15% 0px";

/**
 * Lets the parts inside come in once, when the user scrolls to them. Give those parts one of the
 * "reveal-" classes from "motion.css". Without JavaScript, everything is simply visible.
 */
export function Reveal(props: React.ComponentProps<"div">) {
    const area = useRef<HTMLDivElement>(null);

    useEffect(() => {
        const element = area.current;

        // What the user already sees must not disappear and come in again.
        if (
            !element ||
            element.getBoundingClientRect().top < window.innerHeight
        ) {
            return;
        }

        element.dataset.reveal = "waiting";

        const observer = new IntersectionObserver(
            ([entry]) => {
                if (entry.isIntersecting) {
                    element.dataset.reveal = "shown";
                    observer.disconnect();
                }
            },
            { rootMargin: VISIBLE_AREA },
        );

        observer.observe(element);

        return () => {
            observer.disconnect();
            delete element.dataset.reveal;
        };
    }, []);

    return <div ref={area} {...props} />;
}
