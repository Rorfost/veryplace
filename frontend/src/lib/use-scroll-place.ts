import { useLayoutEffect, useRef } from "react";

/**
 * For a list and its open thing on one screen. Another thing starts at its top. On a phone, the list
 * comes back where the user left it.
 */
export function useScrollPlace(isListOpen: boolean, openId?: string) {
    const listPlace = useRef(0);
    const isFirstView = useRef(true);

    useLayoutEffect(() => {
        if (isFirstView.current) {
            isFirstView.current = false;
        } else {
            window.scrollTo(0, isListOpen ? listPlace.current : 0);
        }

        if (!isListOpen) {
            return;
        }

        const remember = () => {
            listPlace.current = window.scrollY;
        };

        window.addEventListener("scroll", remember, { passive: true });

        return () => window.removeEventListener("scroll", remember);
    }, [isListOpen, openId]);
}
