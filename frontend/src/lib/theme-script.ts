export const THEME_KEY = "veryplace-theme";

export const DARK_DEVICE = "(prefers-color-scheme: dark)";

/**
 * Runs in the <head>, before the browser paints the page, so the wrong theme never flashes. It is
 * plain text because it must work before our own code is loaded. "theme.ts" does the same later,
 * when something changes.
 */
export const applySavedThemeScript = `
(() => {
    const page = document.documentElement;
    let choice;

    try {
        choice = localStorage.getItem("${THEME_KEY}");
    } catch {}

    if (choice !== "light" && choice !== "dark") {
        choice = "system";
    }

    page.dataset.theme = choice;

    if (choice === "dark" || (choice === "system" && matchMedia("${DARK_DEVICE}").matches)) {
        page.classList.add("dark");
    }
})();
`;
