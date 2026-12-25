"use client";

import { useSyncExternalStore } from "react";
import { DARK_DEVICE, THEME_KEY } from "./theme-script";

export type Theme = "light" | "dark";

/** In the storage of the browser while the account does not have the last choice yet. */
const UNSAVED_KEY = "veryplace-theme-unsaved";

const listeners = new Set<() => void>();
const choiceListeners = new Set<(theme: Theme) => void>();

/** Some browsers block storage. Then nothing is saved, and the theme lasts until the page is closed. */
function withStorage<T>(action: (storage: Storage) => T) {
    try {
        return action(localStorage);
    } catch {
        return undefined;
    }
}

/** Undefined when the user has not chosen a theme in this browser. */
function readSavedTheme(): Theme | undefined {
    const saved = withStorage((storage) => storage.getItem(THEME_KEY));

    return isTheme(saved) ? saved : undefined;
}

function isTheme(value: unknown): value is Theme {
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

    // Older browsers cannot do this, and a hidden tab must not. They change the colors at once.
    if (!document.startViewTransition || document.hidden || wantsLessMotion) {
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
    const saved = readSavedTheme();

    if (saved) {
        document.documentElement.dataset.theme = saved;
    }

    showTheme(saved ?? readDeviceTheme());
}

function keepTheme(theme: Theme) {
    document.documentElement.dataset.theme = theme;

    if (theme !== readTheme()) {
        wipeToTheme(theme);
    }

    withStorage((storage) => storage.setItem(THEME_KEY, theme));
}

/** For every theme button. It works without a login too. "AccountTheme" saves it in the account. */
export function chooseTheme(theme: Theme) {
    keepTheme(theme);
    withStorage((storage) => storage.setItem(UNSAVED_KEY, "yes"));

    choiceListeners.forEach((listener) => listener(theme));
}

/** Runs when the user chooses a theme in this tab. Returns a function that stops it. */
export function onThemeChoice(listener: (theme: Theme) => void) {
    choiceListeners.add(listener);

    return () => {
        choiceListeners.delete(listener);
    };
}

/** The last choice in this browser, as long as the account does not have it. */
export function readUnsavedTheme() {
    const isUnsaved = withStorage((storage) => storage.getItem(UNSAVED_KEY));

    return isUnsaved ? readSavedTheme() : undefined;
}

export function markThemeAsSaved(theme: Theme) {
    // The user may have chosen another one while we were saving this one.
    if (readUnsavedTheme() === theme) {
        withStorage((storage) => storage.removeItem(UNSAVED_KEY));
    }
}

/** The user chose this theme earlier, maybe on another device. */
export function takeThemeOfAccount(theme: Theme) {
    if (document.documentElement.dataset.theme !== theme) {
        keepTheme(theme);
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
