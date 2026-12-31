import { useEffect } from "react";

/** After this time, the page has everything. */
const WATCH_FOR = 5000;

const OWN_MOVES = ["wheel", "touchstart", "pointerdown", "keydown"];

/**
 * Shows the part of a long page that the address asks for, such as "/settings#about". The browser
 * does this only one time, but the parts above still load and push it away.
 */
export function useOpenPart() {
    useEffect(() => {
        const part = document.getElementById(window.location.hash.slice(1));

        if (!part) {
            return;
        }

        const page = new ResizeObserver(() => part.scrollIntoView());
        const stop = () => page.disconnect();
        const timer = setTimeout(stop, WATCH_FOR);

        page.observe(document.body);
        // From here on, the user decides where to look.
        OWN_MOVES.forEach((move) =>
            window.addEventListener(move, stop, { once: true, passive: true }),
        );

        return () => {
            stop();
            clearTimeout(timer);
            OWN_MOVES.forEach((move) => window.removeEventListener(move, stop));
        };
    }, []);
}
