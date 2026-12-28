import type { VariantProps } from "class-variance-authority";
import { cn } from "cn";
import { DownloadIcon } from "lucide-react";
import { buttonVariants } from "@/components/ui/button-variants";

type DownloadLinkProps = Omit<React.ComponentProps<"a">, "children"> &
    VariantProps<typeof buttonVariants> & {
        /** An address of our own API. */
        href: string;
        /** Without it, the browser takes the name that the server sends. */
        fileName?: string;
        /** Such as "Download". */
        label: string;
        /** For a list, where the words would repeat in each row. Screen readers still get them. */
        hasOnlyIcon?: boolean;
    };

/** Saves a file. It is a normal link, because Next.js would load the file as a page. */
function DownloadLink({
    fileName = "",
    label,
    hasOnlyIcon = false,
    variant,
    size = hasOnlyIcon ? "icon" : undefined,
    className,
    ...props
}: DownloadLinkProps) {
    return (
        <a
            data-slot="download-link"
            download={fileName}
            aria-label={hasOnlyIcon ? label : undefined}
            className={cn(buttonVariants({ variant, size }), className)}
            {...props}
        >
            <DownloadIcon aria-hidden="true" />
            {!hasOnlyIcon && label}
        </a>
    );
}

export { DownloadLink };
