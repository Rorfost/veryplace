import Link from "next/link";
import { cn } from "cn";
import { useMyWork } from "@/features/work/queries";
import { GIVEN } from "../tasks-address";

/** Changes between the own tasks and what the user does in collections. */
export function TaskLists({ isGiven }: { isGiven: boolean }) {
    const open =
        useMyWork().data?.work.filter(({ isDone }) => !isDone).length ?? 0;

    // Most people never took something, and they do not need this line.
    if (open === 0 && !isGiven) {
        return null;
    }

    const lists = [
        { href: "/tasks", name: "My tasks", isOpen: !isGiven },
        {
            href: `/tasks/${GIVEN}`,
            name: open > 0 ? `Given to me (${open})` : "Given to me",
            isOpen: isGiven,
        },
    ];

    return (
        <nav aria-label="Lists" className="mt-4 mb-6 flex gap-2">
            {lists.map(({ href, name, isOpen }) => (
                <Link
                    key={href}
                    href={href}
                    prefetch={false}
                    aria-current={isOpen ? "page" : undefined}
                    className={cn(
                        "flex min-h-control items-center rounded-lg border px-4 font-medium transition-colors duration-150 hover:bg-muted focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring motion-reduce:transition-none",
                        isOpen &&
                            "border-primary bg-soft text-soft-foreground hover:bg-soft",
                    )}
                >
                    {name}
                </Link>
            ))}
        </nav>
    );
}
