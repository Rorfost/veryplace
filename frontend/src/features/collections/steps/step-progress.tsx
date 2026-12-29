type StepProgressProps = {
    ticked: number;
    all: number;
    /** Who else sees it, and where it is saved. */
    text: string;
};

/** How far this person is. */
export function StepProgress({ ticked, all, text }: StepProgressProps) {
    return (
        <div role="status">
            <p className="font-medium tabular-nums">
                {ticked === all
                    ? `All ${all} steps ticked`
                    : `${ticked} of ${all} steps ticked`}
            </p>

            <div
                aria-hidden="true"
                className="mt-2 h-2 overflow-hidden rounded-full bg-secondary-hover"
            >
                <div
                    className="h-full rounded-full bg-primary transition-[width] duration-300 ease-out motion-reduce:transition-none"
                    style={{ width: `${(ticked / all) * 100}%` }}
                />
            </div>

            <p className="mt-2 text-sm text-muted-foreground">{text}</p>
        </div>
    );
}
