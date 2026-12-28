import Link from "next/link";
import { cn } from "cn";

const link =
    "rounded-sm underline decoration-1 underline-offset-4 hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring";

/**
 * Next to a button that makes an account or shares something without one.
 *
 * @param action such as "With a new account"
 */
export function AgreementNote({
    action,
    className,
}: {
    action: string;
    className?: string;
}) {
    return (
        <p
            className={cn(
                "text-sm text-pretty text-muted-foreground",
                className,
            )}
        >
            {action}, you agree to our{" "}
            <Link href="/terms" className={link}>
                terms
            </Link>{" "}
            and say that you are at least 18. Our{" "}
            <Link href="/privacy" className={link}>
                privacy policy
            </Link>{" "}
            tells you what we save.
        </p>
    );
}
