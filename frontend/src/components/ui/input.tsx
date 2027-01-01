import { Input as InputPrimitive } from "@base-ui/react/input";
import { cn } from "cn";

/** Inside a Field, it gets its label, help text and error state by itself. */
function Input({ className, ...props }: React.ComponentProps<"input">) {
    return (
        <InputPrimitive
            data-slot="input"
            className={cn(
                // Text below 16 px makes phones zoom in when the user taps the input.
                "h-control w-full min-w-0 rounded-lg border border-input bg-card px-3 text-base text-foreground placeholder:text-muted-foreground",
                "transition-[border-color,box-shadow] duration-150 outline-none motion-reduce:transition-none",
                "hover:border-input-hover focus-visible:border-ring focus-visible:ring-1 focus-visible:ring-ring",
                "disabled:cursor-not-allowed disabled:border-border disabled:bg-muted disabled:text-muted-foreground disabled:opacity-70",
                "read-only:bg-muted",
                "aria-invalid:border-error aria-invalid:focus-visible:border-error aria-invalid:focus-visible:ring-error",
                className,
            )}
            {...props}
        />
    );
}

export { Input };
