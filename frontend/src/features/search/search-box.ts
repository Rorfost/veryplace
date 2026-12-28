export const SEARCH_BOX = "search-box";

const findBox = () =>
    document.getElementById(SEARCH_BOX) as HTMLInputElement | null;

/** The old words are selected, so the user can write new ones at once. */
export function focusSearch() {
    const box = findBox();

    box?.focus({ preventScroll: true });
    box?.select();
}

/** When the page opens. On a phone, the keyboard would hide the results that the user came back to. */
export function focusSearchOnOpen() {
    const hasKeyboard = window.matchMedia("(hover: hover)").matches;

    if (hasKeyboard || !findBox()?.value) {
        focusSearch();
    }
}
