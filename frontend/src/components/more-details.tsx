"use client";

import { ChevronRightIcon } from "lucide-react";

type MoreDetailsProps = {
    title: string;
    /** Opens it from the start, when the user needs it now. */
    isOpen?: boolean;
    /** For something that loads only when the user wants to see it. */
    onOpen?: () => void;
    children: React.ReactNode;
};

/** Something that only a few people need, behind its title. */
export function MoreDetails({
    title,
    isOpen,
    onOpen,
    children,
}: MoreDetailsProps) {
    return (
        <details
            open={isOpen}
            onToggle={({ currentTarget }) => currentTarget.open && onOpen?.()}
            className="group"
        >
            <summary className="flex min-h-control w-fit cursor-pointer list-none items-center gap-1 rounded-sm text-link select-none hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring [&::-webkit-details-marker]:hidden">
                <ChevronRightIcon
                    aria-hidden="true"
                    className="-ml-1 size-5 transition-transform duration-150 group-open:rotate-90 motion-reduce:transition-none"
                />
                {title}
            </summary>

            <div className="pt-1 pb-3">{children}</div>
        </details>
    );
}
