import { SparkleIcon } from "lucide-react";

/** Behind the name of something that is new or changed. */
export const NewsMark = () => (
    <span className="mt-0.5 shrink-0 rounded-sm bg-mark px-1.5 text-sm font-semibold text-mark-foreground">
        New
    </span>
);

/** Above the things, so nobody has to look for the marks. */
export function NewsLine({ count }: { count: number }) {
    return (
        count > 0 && (
            <p className="mb-3 flex items-start gap-2">
                <SparkleIcon
                    aria-hidden="true"
                    className="mt-1 size-4 shrink-0 fill-mark"
                />
                {count === 1
                    ? "1 thing is new or changed since your last visit."
                    : `${count} things are new or changed since your last visit.`}
            </p>
        )
    );
}
