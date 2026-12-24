"use client";

import { useEffect, useRef } from "react";

type FormHeadingProps = {
    title: string;
    /** For a heading that takes the place of a form. Screen readers then learn what is here now. */
    takesFocus?: boolean;
    children: React.ReactNode;
};

/** The heading above a form of an account, with a short text below it. */
export function FormHeading({ title, takesFocus, children }: FormHeadingProps) {
    const heading = useRef<HTMLHeadingElement>(null);

    useEffect(() => {
        if (takesFocus) {
            heading.current?.focus();
        }
    }, [takesFocus]);

    return (
        <div className="mb-7">
            <h1
                ref={heading}
                tabIndex={takesFocus ? -1 : undefined}
                className="font-display text-3xl font-bold tracking-tight outline-none"
            >
                {title}
            </h1>
            <p className="mt-2 text-pretty text-muted-foreground">{children}</p>
        </div>
    );
}
