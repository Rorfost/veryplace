import { cn } from "cn";
import {
    CircleAlertIcon,
    CircleCheckIcon,
    InfoIcon,
    TriangleAlertIcon,
} from "lucide-react";

type Status = "info" | "success" | "warning" | "error";

const icons = {
    info: { Icon: InfoIcon, color: "text-info" },
    success: { Icon: CircleCheckIcon, color: "text-success" },
    warning: { Icon: TriangleAlertIcon, color: "text-warning" },
    error: { Icon: CircleAlertIcon, color: "text-error" },
};

/** Each status has its own shape, so nobody needs to see the color to understand it. */
function StatusIcon({
    status,
    className,
}: {
    status: Status;
    className?: string;
}) {
    const { Icon, color } = icons[status];

    return (
        <Icon
            aria-hidden="true"
            className={cn("size-5 shrink-0", color, className)}
        />
    );
}

export { StatusIcon, type Status };
