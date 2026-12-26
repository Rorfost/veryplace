import { SearchIcon } from "lucide-react";
import { Input } from "@/components/ui/input";

type SearchInputProps = Omit<
    React.ComponentProps<typeof Input>,
    "type" | "aria-label"
> & {
    /** Such as "Search your links". Nobody sees it, because the icon says the same. */
    label: string;
};

/** An input that searches a list while the user types. */
function SearchInput({ label, ...props }: SearchInputProps) {
    return (
        <div data-slot="search-input" className="relative">
            <SearchIcon
                aria-hidden="true"
                className="pointer-events-none absolute top-1/2 left-3 size-5 -translate-y-1/2 text-muted-foreground"
            />
            <Input
                type="search"
                aria-label={label}
                autoComplete="off"
                autoCapitalize="none"
                spellCheck={false}
                className="pl-10.5"
                {...props}
            />
        </div>
    );
}

export { SearchInput };
