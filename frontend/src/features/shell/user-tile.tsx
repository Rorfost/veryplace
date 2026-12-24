import { cn } from "cn";

/** A small tile with the first letter of the name, until users can have a picture. */
export function UserTile({
    name,
    className,
}: {
    name: string;
    className?: string;
}) {
    // Finds letters as people see them. An emoji can be many characters for JavaScript.
    const [firstLetter] = new Intl.Segmenter().segment(name.toUpperCase());

    return (
        <span
            aria-hidden="true"
            data-block="sky"
            className={cn(
                "grid size-10 shrink-0 place-items-center font-display text-lg font-bold",
                className,
            )}
        >
            {firstLetter?.segment}
        </span>
    );
}
