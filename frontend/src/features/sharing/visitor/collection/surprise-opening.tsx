import { useEffect, useEffectEvent, useState } from "react";
import { Fan } from "@/components/fan";

/** The surprise that this page opened a moment ago. After a reload, it is not new anymore. */
let newSurprise: string | undefined;

export function rememberSurprise(visitKey: string) {
    newSurprise = visitKey;
}

const TIME_TO_OPEN = 1700;

type SurpriseOpeningProps = { visitKey: string; children: React.ReactNode };

/**
 * Something that waited for its day opens with the fan of our logo, once. A person who does not want
 * things to move sees everything at once.
 */
export function SurpriseOpening({ visitKey, children }: SurpriseOpeningProps) {
    const [isOpening, setIsOpening] = useState(
        () =>
            newSurprise === visitKey &&
            !window.matchMedia("(prefers-reduced-motion: reduce)").matches,
    );

    const finish = useEffectEvent(() => {
        newSurprise = undefined;
        setIsOpening(false);
    });

    useEffect(() => {
        const timer = setTimeout(() => finish(), TIME_TO_OPEN);

        return () => clearTimeout(timer);
    }, []);

    if (!isOpening) {
        return children;
    }

    return (
        <div className="my-auto flex flex-col items-center gap-6">
            <Fan className="[--leaf:6rem] sm:[--leaf:7.5rem]" />
            <p
                role="status"
                className="font-display text-2xl font-bold tracking-tight"
            >
                Here it is…
            </p>
        </div>
    );
}
