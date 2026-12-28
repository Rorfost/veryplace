import { cn } from "cn";
import { buttonVariants } from "@/components/ui/button-variants";

/**
 * The first stop of the Tab key. It jumps over the menu to the element with the id "page", which
 * needs tabIndex={-1} to get the focus.
 */
export function SkipLink() {
    return (
        <a
            href="#page"
            // The light button for navy areas is easy to see on every page.
            data-field="brand"
            className={cn(
                buttonVariants(),
                "fixed top-3 left-1/2 z-50 -translate-x-1/2 shadow-overlay not-focus:sr-only",
            )}
        >
            Skip to the page
        </a>
    );
}
