import { cn } from "cn";
import { CopyButton } from "@/components/ui/copy-button";

/** A command or an answer, with a button to copy it. */
export function CodeBox({
    code,
    label,
    className,
}: {
    code: string;
    /** For screen readers and the button, such as "Copy the command". */
    label: string;
    className?: string;
}) {
    return (
        <div
            className={cn(
                "relative rounded-lg border bg-card font-mono text-sm",
                className,
            )}
        >
            <pre
                translate="no"
                tabIndex={0}
                className="max-h-96 overflow-auto p-4 pr-14 leading-relaxed focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring"
            >
                {code}
            </pre>
            <CopyButton
                text={code}
                label={label}
                hasOnlyIcon
                variant="ghost"
                className="absolute top-1.5 right-1.5 bg-card"
            />
        </div>
    );
}
