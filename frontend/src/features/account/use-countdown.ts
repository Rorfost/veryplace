import { useEffect, useState } from "react";

/** The backend sends at most one link by email per minute. */
export const SECONDS_BETWEEN_LINKS = 60;

/** Counts down to 0, one step each second. Returns the seconds that are left and a way to start again. */
export function useCountdown(seconds: number) {
    const [secondsLeft, setSecondsLeft] = useState(seconds);
    const isRunning = secondsLeft > 0;

    useEffect(() => {
        if (!isRunning) {
            return;
        }

        const timer = setInterval(
            () => setSecondsLeft((current) => current - 1),
            1000,
        );

        return () => clearInterval(timer);
    }, [isRunning]);

    return [secondsLeft, setSecondsLeft] as const;
}

export function toShortTime(seconds: number) {
    return seconds > 60 ? `${Math.ceil(seconds / 60)} min` : `${seconds} s`;
}
