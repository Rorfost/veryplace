"use client";

import { useSyncExternalStore } from "react";
import { DARK_DEVICE, THEME_KEY } from "./theme-script";

export type Theme = "light" | "dark";

const listeners = new Set<() => void>();

function isTheme(value: string | null): value is Theme {
    return value === "light" || value === "dark";
}

/** The page itself is the one place that knows the theme, in the "dark" class of <html>. */
function readTheme(): Theme {
    return document.documentElement.classList.contains("dark")
        ? "dark"
        : "light";
}

function readDeviceTheme(): Theme {
    return window.matchMedia(DARK_DEVICE).matches ? "dark" : "light";
}

function showTheme(theme: Theme) {
    const page = document.documentElement;

    // Without this, each part of the page would fade to its new color at a different speed.
    page.dataset.themeChanging = "";
    page.classList.toggle("dark", theme === "dark");

    // Reading a style makes the browser apply the new colors now.
    void window.getComputedStyle(page).color;
    delete page.dataset.themeChanging;

    listeners.forEach((listener) => listener());
}

/** The new theme comes down over the old one. See "data-theme-wipe" in "motion.css". */
function wipeToTheme(theme: Theme) {
    const page = document.documentElement;
    const wantsLessMotion = window.matchMedia(
        "(prefers-reduced-motion: reduce)",
    ).matches;

    // Older browsers cannot do this and change the colors at once.
    if (!document.startViewTransition || wantsLessMotion) {
        showTheme(theme);
        return;
    }

    page.dataset.themeWipe = "";

    document
        .startViewTransition(() => showTheme(theme))
        .finished.finally(() => {
            delete page.dataset.themeWipe;
        });
}

/** For a page without our script in the <head>. */
export function showSavedTheme() {
    let saved: string | null = null;

    try {
        saved = localStorage.getItem(THEME_KEY);
    } catch {
        // Some browsers block storage. The page then follows the device.
    }

    if (isTheme(saved)) {
        document.documentElement.dataset.theme = saved;
    }

    showTheme(isTheme(saved) ? saved : readDeviceTheme());
}

export function chooseTheme(theme: Theme) {
    document.documentElement.dataset.theme = theme;
    wipeToTheme(theme);

    try {
        localStorage.setItem(THEME_KEY, theme);
    } catch {
        // Some browsers block storage. The theme then lasts until the page is closed.
    }
}

/**
 * Keeps an open page right when the theme changes somewhere else: in another tab, or on the device
 * as long as the user has not chosen a theme. Returns a function that stops it.
 */
export function startThemeSync() {
    const page = document.documentElement;
    const device = window.matchMedia(DARK_DEVICE);

    function handleDeviceChange() {
        if (!page.dataset.theme) {
            showTheme(readDeviceTheme());
        }
    }

    function handleStorageChange(event: StorageEvent) {
        // The key is null when another tab cleared all saved values.
        if (event.key !== THEME_KEY && event.key !== null) {
            return;
        }

        if (isTheme(event.newValue)) {
            page.dataset.theme = event.newValue;
            showTheme(event.newValue);
        } else {
            delete page.dataset.theme;
            showTheme(readDeviceTheme());
        }
    }

    device.addEventListener("change", handleDeviceChange);
    window.addEventListener("storage", handleStorageChange);

    return () => {
        device.removeEventListener("change", handleDeviceChange);
        window.removeEventListener("storage", handleStorageChange);
    };
}

function subscribe(listener: () => void) {
    listeners.add(listener);

    return () => {
        listeners.delete(listener);
    };
}

/** The server cannot know the theme, so it always answers "light". */
export function useTheme(): Theme {
    return useSyncExternalStore(subscribe, readTheme, () => "light");
}
