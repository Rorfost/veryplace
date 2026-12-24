"use client";

import { Fragment, useLayoutEffect, useState } from "react";

/**
 * Next.js keeps a page in memory when the user opens another one. This makes the page inside start
 * again when the user leaves it, so no password and no old message stay behind.
 */
export function FreshVisit({ children }: { children: React.ReactNode }) {
    const [visit, setVisit] = useState(0);

    useLayoutEffect(() => () => setVisit((current) => current + 1), []);

    return <Fragment key={visit}>{children}</Fragment>;
}
