import { useEffect } from "react";
import { reloadPage } from "./fresh-page";

/**
 * The Back button can show a page from the memory of the browser, just as it was when the user left
 * it, without asking the server. This loads such a page again.
 */
export function useReloadOnBack() {
    useEffect(() => {
        function handlePageShow(event: PageTransitionEvent) {
            if (event.persisted) {
                reloadPage();
            }
        }

        window.addEventListener("pageshow", handlePageShow);

        return () => window.removeEventListener("pageshow", handlePageShow);
    }, []);
}
