"use client";

import { useEffect } from "react";
import { startThemeSync } from "@/lib/theme";

/** Shows nothing. The root layout has it once, so every page follows a change of the theme. */
export function ThemeSync() {
    useEffect(() => startThemeSync(), []);

    return null;
}
