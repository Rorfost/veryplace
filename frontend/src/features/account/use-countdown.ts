import { useEffect, useState } from "react";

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
