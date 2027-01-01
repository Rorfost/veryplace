type SectionProps = {
    title: string;
    description: string;
    children: React.ReactNode;
};

export function Section({ title, description, children }: SectionProps) {
    return (
        <section className="mt-11 border-t pt-6">
            <h2 className="font-display text-2xl font-bold tracking-tight">
                {title}
            </h2>

            <p className="mt-2 mb-6 max-w-xl text-pretty text-muted-foreground">
                {description}
            </p>

            {children}
        </section>
    );
}

/** Shows the same example in the light and the dark theme, next to each other. */
export function ThemePair({ children }: { children: React.ReactNode }) {
    return (
        <div className="grid gap-4 lg:grid-cols-2">
            {["light", "dark"].map((theme) => (
                <div
                    key={theme}
                    className={`${theme} @container min-w-0 rounded-xl border bg-background p-5 text-foreground sm:p-6`}
                >
                    {children}
                </div>
            ))}
        </div>
    );
}

/** A small group of examples with a name. */
export function Example({
    title,
    children,
}: {
    title: string;
    children: React.ReactNode;
}) {
    return (
        <div className="not-first:mt-6">
            <h3 className="mb-3 text-sm font-medium text-muted-foreground">
                {title}
            </h3>

            {children}
        </div>
    );
}
