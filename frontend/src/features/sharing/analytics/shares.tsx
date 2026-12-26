import { useId } from "react";

export type Share = { name: string; opens: number };

type SharesProps = {
    title: string;
    shares: Share[];
    /** All opens. The bar of a share is as long as its part of them. */
    total: number;
};

/** How the opens are split, such as by kind of device. */
export function Shares({ title, shares, total }: SharesProps) {
    const titleId = useId();

    return (
        <section aria-labelledby={titleId} className="min-w-0 flex-1">
            <h3 id={titleId} className="font-semibold">
                {title}
            </h3>

            <ul className="mt-3 flex flex-col gap-3">
                {shares.map(({ name, opens }) => (
                    <li key={name}>
                        <div className="flex justify-between gap-4">
                            <span className="truncate">{name}</span>
                            <span className="tabular-nums">
                                {opens.toLocaleString("en")}
                            </span>
                        </div>

                        <div
                            aria-hidden="true"
                            className="mt-1 h-1.5 rounded-full bg-muted"
                        >
                            <div
                                className="h-full min-w-1.5 rounded-full bg-primary"
                                style={{ width: `${(opens / total) * 100}%` }}
                            />
                        </div>
                    </li>
                ))}
            </ul>
        </section>
    );
}
