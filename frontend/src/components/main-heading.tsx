"use client";

import { useLayoutEffect, useRef } from "react";
import { cn } from "cn";

type MainHeadingProps = {
    /**
     * For a heading that takes the place of something that the user just used, such as a form. The
     * focus would be lost with it, and a screen reader would not say what is here now.
     */
    takesFocus?: boolean;
    className?: string;
    children: React.ReactNode;
};

/** The name of the page. */
export function MainHeading({
    takesFocus = false,
    className,
    children,
}: MainHeadingProps) {
    const heading = useRef<HTMLHeadingElement>(null);

    // In the same moment as the heading appears. A normal effect runs a little later.
    useLayoutEffect(() => {
        if (takesFocus) {
            heading.current?.focus();
        }
    }, [takesFocus]);

    return (
        <h1
            ref={heading}
            tabIndex={takesFocus ? -1 : undefined}
            className={cn(
                "font-display font-bold tracking-tight text-balance outline-none",
                className,
            )}
        >
            {children}
        </h1>
    );
}
