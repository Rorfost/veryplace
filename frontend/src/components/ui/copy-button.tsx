"use client";

import { useEffect, useState } from "react";
import { cn } from "cn";
import { CheckIcon, CopyIcon, XIcon } from "lucide-react";
import { Button, type ButtonProps } from "@/components/ui/button";

/** Long enough to notice it, and short enough to copy again. */
const SHOW_RESULT_FOR_MS = 2500;

const results = {
    copied: { icon: CheckIcon, label: "Copied" },
    failed: { icon: XIcon, label: "Not copied" },
};

type CopyButtonProps = Omit<ButtonProps, "children" | "onClick"> & {
    /** What people can paste after the click. */
    text: string;
    /** Such as "Copy link". */
    label: string;
    /** For a list, where the words would repeat in each row. Screen readers still get them. */
    hasOnlyIcon?: boolean;
};

/** Copies a text, and says on the button itself if it worked. */
function CopyButton({
    text,
    label,
    hasOnlyIcon = false,
    size = hasOnlyIcon ? "icon" : undefined,
    ...props
}: CopyButtonProps) {
    const [result, setResult] = useState<keyof typeof results | null>(null);

    useEffect(() => {
        if (!result) {
            return;
        }

        const timer = setTimeout(() => setResult(null), SHOW_RESULT_FOR_MS);

        return () => clearTimeout(timer);
    }, [result]);

    async function copy() {
        try {
            // Browsers have it only on a page with https.
            await navigator.clipboard.writeText(text);
            setResult("copied");
        } catch {
            setResult("failed");
        }
    }

    const Icon = result ? results[result].icon : CopyIcon;
    const shownLabel = result ? results[result].label : label;

    return (
        <>
            <Button
                size={size}
                aria-label={hasOnlyIcon ? label : undefined}
                onClick={copy}
                {...props}
            >
                <Icon aria-hidden="true" />

                {!hasOnlyIcon && (
                    // Both labels take the same place, so the button never changes its width.
                    <span className="grid justify-items-start *:col-start-1 *:row-start-1">
                        <span className={cn(result && "invisible")}>
                            {label}
                        </span>
                        {result && <span>{shownLabel}</span>}
                    </span>
                )}
            </Button>

            <span role="status" className="sr-only">
                {result && results[result].label}
            </span>
        </>
    );
}

export { CopyButton };
