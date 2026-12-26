import { useEffect, useState } from "react";

/** Follows a value, but only when it stays the same for a moment. So not every letter is a request. */
export function useSettled(value: string, milliseconds: number) {
    const [settled, setSettled] = useState(value);

    useEffect(() => {
        const timer = setTimeout(() => setSettled(value), milliseconds);

        return () => clearTimeout(timer);
    }, [value, milliseconds]);

    return settled;
}
