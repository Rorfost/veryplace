import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { focusSearch } from "@/features/search/search-box";
import { searchPage } from "./menu-pages";

/** Ctrl + K, or Command + K on a Mac, opens the search from every page. */
export function useSearchShortcut() {
    const router = useRouter();

    useEffect(() => {
        function openSearch(event: KeyboardEvent) {
            const isShortcut =
                event.key.toLowerCase() === "k" &&
                (event.ctrlKey || event.metaKey) &&
                !event.altKey &&
                !event.shiftKey;

            // The editor of a note uses the same keys for a link. And nobody loses a half-filled dialog.
            const isTaken =
                event.defaultPrevented ||
                (event.target instanceof Element &&
                    event.target.closest("[role=dialog], [role=alertdialog]"));

            if (!isShortcut || isTaken) {
                return;
            }

            event.preventDefault();

            if (window.location.pathname === searchPage.address) {
                focusSearch();
            } else {
                router.push(searchPage.address);
            }
        }

        // On the window, so it comes after everything on the page.
        window.addEventListener("keydown", openSearch);

        return () => window.removeEventListener("keydown", openSearch);
    }, [router]);
}
