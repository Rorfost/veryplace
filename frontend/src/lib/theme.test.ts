import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { changeDeviceTheme } from "@/test/device-theme";
import { chooseTheme, startThemeSync, useThemeChoice } from "./theme";
import { THEME_KEY, applySavedThemeScript } from "./theme-script";

const page = document.documentElement;

/** Runs the script the same way the browser does, before React starts. */
function openPage() {
    page.className = "font-class";
    delete page.dataset.theme;

    new Function(applySavedThemeScript)();
}

afterEach(() => vi.unstubAllGlobals());

describe("before the first paint", () => {
    test.each([
        { saved: null, device: "light", expected: "light" },
        { saved: null, device: "dark", expected: "dark" },
        { saved: "system", device: "light", expected: "light" },
        { saved: "system", device: "dark", expected: "dark" },
        { saved: "light", device: "dark", expected: "light" },
        { saved: "dark", device: "light", expected: "dark" },
        { saved: "unknown", device: "dark", expected: "dark" },
    ] as const)(
        "saved $saved on a $device device opens in $expected",
        ({ saved, device, expected }) => {
            changeDeviceTheme(device);

            if (saved) {
                localStorage.setItem(THEME_KEY, saved);
            }

            openPage();

            expect(page.classList.contains("dark")).toBe(expected === "dark");
            expect(page).toHaveClass("font-class");
        },
    );

    test("the page follows the device when the browser blocks storage", () => {
        vi.stubGlobal("localStorage", undefined);
        changeDeviceTheme("dark");

        openPage();

        expect(page).toHaveClass("dark");
    });
});

describe("choosing a theme", () => {
    test.each(["light", "dark"] as const)(
        "%s is used at once and after a reload, whatever the device says",
        (theme) => {
            changeDeviceTheme(theme === "dark" ? "light" : "dark");
            openPage();
            const { result } = renderHook(() => useThemeChoice());

            act(() => chooseTheme(theme));

            expect(result.current).toBe(theme);
            expect(page.classList.contains("dark")).toBe(theme === "dark");

            openPage();

            expect(page.classList.contains("dark")).toBe(theme === "dark");
        },
    );

    test("system goes back to the theme of the device", () => {
        changeDeviceTheme("dark");
        const { result } = renderHook(() => useThemeChoice());

        act(() => chooseTheme("light"));
        act(() => chooseTheme("system"));

        expect(result.current).toBe("system");
        expect(page).toHaveClass("dark");
    });

    test("it works for this visit when the browser blocks storage", () => {
        vi.stubGlobal("localStorage", undefined);
        const { result } = renderHook(() => useThemeChoice());

        act(() => chooseTheme("dark"));

        expect(result.current).toBe("dark");
        expect(page).toHaveClass("dark");
    });
});

describe("while the page is open", () => {
    let stopSync = () => {};

    beforeEach(() => {
        stopSync = startThemeSync();
    });

    afterEach(() => stopSync());

    test("system changes together with the device", () => {
        openPage();

        changeDeviceTheme("dark");
        expect(page).toHaveClass("dark");

        changeDeviceTheme("light");
        expect(page).not.toHaveClass("dark");
    });

    test("a chosen theme stays when the device changes", () => {
        chooseTheme("light");

        changeDeviceTheme("dark");

        expect(page).not.toHaveClass("dark");
    });

    test("a choice in another tab is used here too", () => {
        const { result } = renderHook(() => useThemeChoice());

        act(() => {
            window.dispatchEvent(
                new StorageEvent("storage", {
                    key: THEME_KEY,
                    newValue: "dark",
                }),
            );
        });

        expect(result.current).toBe("dark");
        expect(page).toHaveClass("dark");
    });

    test("other saved values from another tab change nothing", () => {
        chooseTheme("dark");

        window.dispatchEvent(
            new StorageEvent("storage", { key: "other", newValue: "light" }),
        );

        expect(page).toHaveClass("dark");
    });
});
