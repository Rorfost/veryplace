import { cva, type VariantProps } from "class-variance-authority";
import { cn } from "cn";
import { StatusIcon } from "@/components/ui/status-icon";

const alertVariants = cva(
    "flex w-full gap-3 rounded-lg p-4 text-base text-foreground",
    {
        variants: {
            variant: {
                info: "bg-info-soft",
                success: "bg-success-soft",
                warning: "bg-warning-soft",
                error: "bg-error-soft",
            },
        },
    },
);

type AlertProps = React.ComponentProps<"div"> &
    Required<Pick<VariantProps<typeof alertVariants>, "variant">>;

/** A message inside the page. It stays until the reason for it is gone. */
function Alert({ className, variant, children, ...props }: AlertProps) {
    const isUrgent = variant === "error" || variant === "warning";

    return (
        <div
            data-slot="alert"
            role={isUrgent ? "alert" : "status"}
            className={cn(alertVariants({ variant }), className)}
            {...props}
        >
            <StatusIcon status={variant ?? "info"} className="mt-0.5" />

            <div className="flex min-w-0 flex-1 flex-col gap-1 wrap-break-word">
                {children}
            </div>
        </div>
    );
}

function AlertTitle({ className, ...props }: React.ComponentProps<"p">) {
    return (
        <p
            data-slot="alert-title"
            className={cn("font-semibold text-pretty", className)}
            {...props}
        />
    );
}

function AlertDescription({ className, ...props }: React.ComponentProps<"p">) {
    return (
        <p
            data-slot="alert-description"
            className={cn("text-pretty text-muted-foreground", className)}
            {...props}
        />
    );
}

export { Alert, AlertDescription, AlertTitle };
