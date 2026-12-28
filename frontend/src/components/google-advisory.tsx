import { cn } from "cn";

/** Google asks for this line next to every warning that comes from its list of dangerous websites. */
export function GoogleAdvisory({ className }: { className?: string }) {
    return (
        <a
            href="https://docs.cloud.google.com/web-risk/docs/advisory"
            target="_blank"
            rel="noreferrer"
            className={cn(
                "w-fit rounded-sm text-sm text-link underline decoration-1 underline-offset-4 hover:decoration-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring",
                className,
            )}
        >
            Advisory provided by Google
        </a>
    );
}
