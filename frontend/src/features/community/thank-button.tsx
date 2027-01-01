import { useState } from "react";
import { cn } from "cn";
import { HeartIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { LogInToTakePart } from "@/features/wanted-tap/log-in-to-take-part";
import { rememberTap } from "@/features/wanted-tap/wanted-tap";
import { countOf } from "@/lib/count-of";
import { useThank } from "./mutations";
import type { PublicCollection } from "./queries";

type ThankButtonProps = {
    collection: PublicCollection;
    /** False for a visitor without a login. The login comes after the tap. */
    isLoggedIn: boolean;
    className?: string;
};

/** A heart with a number, like everybody knows it. Nobody sees who tapped it. */
export function ThankButton({
    collection: { id, name, thanks, isThanked, isMine },
    isLoggedIn,
    className,
}: ThankButtonProps) {
    const thank = useThank(id);
    const [needsLogin, setNeedsLogin] = useState(false);

    // The heart changes at once, and the number together with it.
    const isOn = thank.isPending ? thank.variables : isThanked;
    const count = thanks + Number(isOn) - Number(isThanked);

    if (isMine) {
        return (
            <span
                className={cn(
                    "flex items-center gap-1.5 tabular-nums",
                    className,
                )}
            >
                <HeartIcon aria-hidden="true" className="size-4.5" />
                <span className="sr-only">
                    {countOf(thanks, "thank you", "thank yous")}
                </span>
                <span aria-hidden="true">{thanks.toLocaleString("en")}</span>
            </span>
        );
    }

    function change() {
        if (!isLoggedIn) {
            rememberTap({ kind: "thank", collectionId: id });
            setNeedsLogin(true);
            return;
        }

        if (!thank.isPending) {
            thank.mutate(!isOn, { onError: showProblem });
        }
    }

    return (
        <>
            <button
                type="button"
                aria-pressed={isOn}
                aria-label={`Thank you for “${name}”, ${count}`}
                title="Say thank you"
                onClick={change}
                className={cn(
                    "relative flex cursor-pointer items-center gap-1.5 rounded-sm tabular-nums transition-colors after:absolute after:-inset-2.5 hover:text-foreground focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-ring aria-pressed:text-foreground motion-reduce:transition-none",
                    className,
                )}
            >
                <HeartIcon
                    aria-hidden="true"
                    className={cn(
                        "size-4.5 transition-transform duration-200 ease-settle active:scale-90 motion-reduce:transition-none",
                        isOn && "fill-primary text-primary",
                    )}
                />
                {count.toLocaleString("en")}
            </button>
            <LogInToTakePart
                isOpen={needsLogin}
                onClose={() => setNeedsLogin(false)}
                title="Log in to say thank you"
            />
        </>
    );
}
