export type Figure = {
    name: string;
    /** A text already has its unit, such as "1.2 GB". */
    value: number | string;
    /** One more fact about the number. */
    detail?: string;
};

/** Numbers that belong together. The first one is the most important one. */
export function Figures({ figures }: { figures: Figure[] }) {
    return (
        <dl className="grid grid-cols-2 gap-x-6 gap-y-7 @xl:grid-cols-3 @xl:has-[>:nth-child(4):last-child]:grid-cols-4">
            {figures.map(({ name, value, detail }) => (
                <div key={name} className="flex flex-col-reverse justify-end">
                    <dt className="text-pretty text-muted-foreground">
                        {name}
                    </dt>
                    <dd className="font-display text-3xl font-bold tracking-tight tabular-nums">
                        {value.toLocaleString("en")}
                        {detail && (
                            <span className="ml-2 font-sans text-sm font-normal tracking-normal text-muted-foreground">
                                {detail}
                            </span>
                        )}
                    </dd>
                </div>
            ))}
        </dl>
    );
}
