import { ChevronDownIcon, type LucideIcon } from "lucide-react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";

type FilterButtonProps = Omit<
    React.ComponentProps<typeof Button>,
    "children"
> & {
    icon: LucideIcon;
    /** True when the list does not show everything. */
    isOn: boolean;
    /** What is chosen, or the name of the filter. */
    children: string;
};

/** Opens the choices of one filter above a list. */
export function FilterButton({
    icon: Icon,
    isOn,
    className,
    children,
    ...props
}: FilterButtonProps) {
    return (
        <Button
            variant="outline"
            className={cn(
                "min-w-0 justify-start gap-1.5 px-2.5 text-sm font-medium",
                isOn &&
                    "border-transparent bg-soft text-soft-foreground not-data-disabled:hover:border-transparent not-data-disabled:hover:bg-soft",
                className,
            )}
            {...props}
        >
            <Icon aria-hidden="true" className="size-4" />
            <span dir="auto" className="min-w-0 truncate">
                {children}
            </span>
            <ChevronDownIcon
                aria-hidden="true"
                className="ml-auto size-4 opacity-70"
            />
        </Button>
    );
}
