import { itemIcons } from "@/components/item-kinds";
import type { Overview } from "./queries";

type Kind = Overview["sharing"]["kinds"][number];

const looks = {
    LINK: { name: "Links", icon: itemIcons.link },
    TEXT: { name: "Texts", icon: itemIcons.text },
    SECRET: { name: "Secrets", icon: itemIcons.secret },
    FILE: { name: "Files", icon: itemIcons.file },
} satisfies Record<Kind["kind"], unknown>;

const columns = [
    { name: "All", valueOf: ({ items }: Kind) => items },
    { name: "New", valueOf: ({ newItems }: Kind) => newItems },
    { name: "Blocked", valueOf: ({ blockedItems }: Kind) => blockedItems },
    { name: "Opens", valueOf: ({ opens }: Kind) => opens },
];

const cell = "py-3 pl-3 text-right tabular-nums";

/** The numbers of each kind, below each other so they are easy to compare. */
export function SharedKinds({ kinds }: { kinds: Kind[] }) {
    return (
        <table className="w-full">
            <caption className="sr-only">What people share, by kind</caption>

            <thead className="border-b text-sm text-muted-foreground">
                <tr>
                    <th scope="col" className="py-2 text-left font-medium">
                        Kind
                    </th>
                    {columns.map(({ name }) => (
                        <th
                            key={name}
                            scope="col"
                            className="py-2 pl-3 text-right font-medium"
                        >
                            {name}
                        </th>
                    ))}
                </tr>
            </thead>

            <tbody className="divide-y">
                {kinds.map((kind) => {
                    const { name, icon: Icon } = looks[kind.kind];

                    return (
                        <tr key={kind.kind}>
                            <th
                                scope="row"
                                className="py-3 text-left font-medium"
                            >
                                <span className="flex items-center gap-2.5">
                                    <Icon
                                        aria-hidden="true"
                                        className="size-5 shrink-0 text-muted-foreground max-sm:hidden"
                                    />
                                    {name}
                                </span>
                            </th>
                            {columns.map((column) => (
                                <td key={column.name} className={cell}>
                                    {column.valueOf(kind).toLocaleString("en")}
                                </td>
                            ))}
                        </tr>
                    );
                })}
            </tbody>
        </table>
    );
}
