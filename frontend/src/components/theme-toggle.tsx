"use client";

import { MoonIcon, SunIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { chooseTheme, useTheme } from "@/lib/theme";

/**
 * Changes between the light and the dark theme. CSS picks the icon, so the right one shows before
 * our code is loaded.
 */
export function ThemeToggle({ className }: { className?: string }) {
    const isDark = useTheme() === "dark";

    return (
        <Button
            variant="ghost"
            size="icon"
            role="switch"
            aria-checked={isDark}
            aria-label="Dark theme"
            title={isDark ? "Use the light theme" : "Use the dark theme"}
            onClick={() => chooseTheme(isDark ? "light" : "dark")}
            className={className}
        >
            <SunIcon aria-hidden="true" className="dark:hidden" />
            <MoonIcon aria-hidden="true" className="hidden dark:block" />
        </Button>
    );
}
