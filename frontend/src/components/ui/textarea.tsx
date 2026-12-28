import { Field } from "@base-ui/react/field";
import { cn } from "cn";

/** An input with many lines. Inside a Field, it gets its label, help text and error state by itself. */
function Textarea({ className, ...props }: React.ComponentProps<"textarea">) {
    return (
        <Field.Control
            render={
                <textarea
                    data-slot="textarea"
                    className={cn(
                        "min-h-32 w-full min-w-0 rounded-lg border border-input bg-card px-3 py-2.5 text-base text-foreground placeholder:text-muted-foreground",
                        "transition-[border-color,box-shadow] duration-150 outline-none motion-reduce:transition-none",
                        "hover:border-input-hover focus-visible:border-ring focus-visible:ring-1 focus-visible:ring-ring",
                        "disabled:cursor-not-allowed disabled:border-border disabled:bg-muted disabled:text-muted-foreground disabled:opacity-70",
                        "read-only:bg-muted",
                        "aria-invalid:border-error aria-invalid:focus-visible:border-error aria-invalid:focus-visible:ring-error",
                        className,
                    )}
                    {...props}
                />
            }
        />
    );
}

export { Textarea };
