import { cn } from "cn";
import type { Operation } from "./contract";

/** The word says it. The color only helps to see what changes something. */
const looks: Record<Operation["method"], string> = {
    GET: "bg-info-soft text-info",
    POST: "bg-success-soft text-success",
    PUT: "bg-warning-soft text-warning",
    PATCH: "bg-warning-soft text-warning",
    DELETE: "bg-error-soft text-error",
};

export function MethodMark({ method }: { method: Operation["method"] }) {
    return (
        <span
            translate="no"
            className={cn(
                "inline-grid h-6 w-16 shrink-0 place-items-center rounded-md font-mono text-xs font-semibold",
                looks[method],
            )}
        >
            {method}
        </span>
    );
}
