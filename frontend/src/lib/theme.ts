"use client";

import { useSyncExternalStore } from "react";
import { DARK_DEVICE, THEME_KEY } from "./theme-script";

export type Theme = "light" | "dark";

/** What the user chose. "system" uses the theme of the phone or computer. */
export type ThemeChoice = Theme | "system";

const listeners = new Set<() => void>();

function toThemeChoice(value: string | null | undefined): ThemeChoice {
    return value === "light" || value === "dark" ? value : "system";
}

/** The page itself remembers the choice, in the "data-theme" attribute of <html>. */
function readChoice(): ThemeChoice {
    return toThemeChoice(document.documentElement.dataset.theme);
}

function readDeviceTheme(): Theme {
    return window.matchMedia(DARK_DEVICE).matches ? "dark" : "light";
}

function showTheme(choice: ThemeChoice) {
    const page = document.documentElement;
    const theme = choice === "system" ? readDeviceTheme() : choice;

    // Without this, each part of the page would fade to its new color at a different speed.
    page.dataset.themeChanging = "";

    page.dataset.theme = choice;
    page.classList.toggle("dark", theme === "dark");

    // Reading a style makes the browser apply the new colors now.
    void window.getComputedStyle(page).color;
    delete page.dataset.themeChanging;

    listeners.forEach((listener) => listener());
}

export function chooseTheme(choice: ThemeChoice) {
    showTheme(choice);

    try {
        localStorage.setItem(THEME_KEY, choice);
    } catch {
        // Some browsers block storage. The theme then lasts until the page is closed.
    }
}

/**
 * Keeps an open page right when the theme changes somewhere else: on the device, or in another tab.
 * Returns a function that stops it.
 */
export function startThemeSync() {
    const device = window.matchMedia(DARK_DEVICE);

    function handleDeviceChange() {
        showTheme(readChoice());
    }

    function handleStorageChange(event: StorageEvent) {
        // The key is null when another tab cleared all saved values.
        if (event.key === THEME_KEY || event.key === null) {
            showTheme(toThemeChoice(event.newValue));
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

/** The server cannot know the choice, so it always answers "system". */
export function useThemeChoice(): ThemeChoice {
    return useSyncExternalStore(subscribe, readChoice, () => "system");
}
