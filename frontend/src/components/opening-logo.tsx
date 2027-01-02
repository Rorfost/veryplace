import { cn } from "cn";
import { LogoSymbol } from "./logo";

type OpeningLogoProps = {
    /** How large it is, such as "h-20". */
    className?: string;
    /** For screen readers. Without it, the logo is only a picture. */
    label?: string;
};

/** The leaves of the logo close and open again while something large loads, such as a whole page. */
export function OpeningLogo({ className, label }: OpeningLogoProps) {
    return (
        <div role={label ? "status" : undefined}>
            <div aria-hidden="true">
                <LogoSymbol className={cn("logo-opening w-auto", className)} />
            </div>
            {label && <span className="sr-only">{label}</span>}
        </div>
    );
}
