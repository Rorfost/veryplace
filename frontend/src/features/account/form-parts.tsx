import { Alert } from "@/components/ui/alert";

/** The heading above a form of an account, with one line below it. */
export function FormHeading({
    title,
    ref,
    children,
}: {
    title: string;
    /** For a heading that gets the focus when it takes the place of something else. */
    ref?: React.Ref<HTMLHeadingElement>;
    children: React.ReactNode;
}) {
    return (
        <div className="mb-7">
            <h1
                ref={ref}
                tabIndex={ref ? -1 : undefined}
                className="font-display text-3xl font-bold tracking-tight outline-none"
            >
                {title}
            </h1>
            <p className="mt-2 text-pretty text-muted-foreground">{children}</p>
        </div>
    );
}

/** An error that is not about one input. Without a message it shows nothing. */
export function FormError({ children }: { children: React.ReactNode }) {
    if (!children) {
        return null;
    }

    return (
        <Alert variant="error" className="motion-safe:animate-appear">
            {children}
        </Alert>
    );
}

/** A line with "or", between the two ways to log in. */
export function OrLine() {
    return (
        <div className="flex items-center gap-3.5 text-sm text-muted-foreground before:h-px before:flex-1 before:bg-border after:h-px after:flex-1 after:bg-border">
            or
        </div>
    );
}

export const textLink =
    "rounded-sm font-medium text-link underline decoration-1 underline-offset-4 hover:decoration-2 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";
