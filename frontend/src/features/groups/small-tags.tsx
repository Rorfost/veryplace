import type { Group } from "./group-kinds";

/** The tags of a row in a list. Only one line: a tag that does not fit goes to the next one, which nobody sees. */
export function SmallTags({ tags }: { tags: Group[] }) {
    if (tags.length === 0) {
        return null;
    }

    return (
        <span className="mt-1.5 flex h-5.5 flex-wrap gap-x-1.5 gap-y-1 overflow-hidden text-xs font-medium text-muted-foreground group-has-aria-current:text-inherit group-aria-current:text-inherit">
            {tags.map(({ id, name }) => (
                <span
                    key={id}
                    dir="auto"
                    className="max-w-full truncate rounded-md border px-1.5 py-px group-has-aria-current:border-current/25 group-aria-current:border-current/25"
                >
                    {name}
                </span>
            ))}
        </span>
    );
}
