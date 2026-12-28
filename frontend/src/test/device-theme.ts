import type { Theme } from "@/lib/theme";

const listeners = new Set<() => void>();
let isDark = false;

/** The test browser has no device theme, so this gives it one that starts as light. */
export function installDeviceTheme() {
    isDark = false;
    listeners.clear();

    window.matchMedia = (query: string) =>
        ({
            media: query,
            get matches() {
                return query === "(prefers-color-scheme: dark)" && isDark;
            },
            addEventListener: (_: string, listener: () => void) =>
                listeners.add(listener),
            removeEventListener: (_: string, listener: () => void) =>
                listeners.delete(listener),
        }) as unknown as MediaQueryList;
}

/** Does the same as a user who changes the theme in the settings of the device. */
export function changeDeviceTheme(theme: Theme) {
    isDark = theme === "dark";

    listeners.forEach((listener) => listener());
}
