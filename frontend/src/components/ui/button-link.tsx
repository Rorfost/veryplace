import Link from "next/link";
import type { VariantProps } from "class-variance-authority";
import { cn } from "cn";
import { buttonVariants } from "@/components/ui/button-variants";

type ButtonLinkProps = React.ComponentProps<typeof Link> &
    VariantProps<typeof buttonVariants>;

/** A link that looks like a button. Use it to open a page, and Button to do something. */
function ButtonLink({ className, variant, size, ...props }: ButtonLinkProps) {
    return (
        <Link
            data-slot="button-link"
            className={cn(buttonVariants({ variant, size }), className)}
            {...props}
        />
    );
}

export { ButtonLink };
