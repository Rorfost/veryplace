export const THEME_KEY = "veryplace-theme";

export const DARK_DEVICE = "(prefers-color-scheme: dark)";

/**
 * Runs in the <head>, before the browser paints the page, so the wrong theme never flashes. It is
 * plain text because it must work before our own code is loaded. "theme.ts" does the same later,
 * when something changes.
 *
 * "data-theme" is on the page only when the user chose a theme. Without it, the page follows the
 * device.
 */
export const applySavedThemeScript = `
(() => {
    const page = document.documentElement;
    let saved;

    try {
        saved = localStorage.getItem("${THEME_KEY}");
    } catch {}

    const isChosen = saved === "light" || saved === "dark";

    if (isChosen) {
        page.dataset.theme = saved;
    }

    if (isChosen ? saved === "dark" : matchMedia("${DARK_DEVICE}").matches) {
        page.classList.add("dark");
    }
})();
`;
