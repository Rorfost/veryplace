"use client";

import { Fragment, useLayoutEffect, useRef, useState } from "react";

/**
 * Next.js keeps a page in memory when the user opens another one. This makes the page inside start
 * again when the user leaves it, so no password and no old message stay behind.
 */
export function FreshVisit({ children }: { children: React.ReactNode }) {
    const [visit, setVisit] = useState(0);

    const isHere = useRef(false);

    useLayoutEffect(() => {
        isHere.current = true;

        return () => {
            isHere.current = false;

            // While we develop, React pretends one time that the user left, and comes back at once.
            queueMicrotask(() => {
                if (!isHere.current) {
                    setVisit((current) => current + 1);
                }
            });
        };
    }, []);

    return <Fragment key={visit}>{children}</Fragment>;
}
