"use client";

import { useId } from "react";
import { cn } from "cn";
import { MonitorIcon, MoonIcon, SunIcon } from "lucide-react";
import { chooseTheme, useThemeChoice } from "@/lib/theme";

const options = [
    {
        choice: "system",
        label: "System",
        Icon: MonitorIcon,
        iconColor:
            "text-background theme-light:text-muted-foreground theme-dark:text-muted-foreground",
    },
    {
        choice: "light",
        label: "Light",
        Icon: SunIcon,
        iconColor: "text-muted-foreground theme-light:text-background",
    },
    {
        choice: "dark",
        label: "Dark",
        Icon: MoonIcon,
        iconColor: "text-muted-foreground theme-dark:text-background",
    },
] as const;

/**
 * Lets the user choose the theme. Like in the logo, a ball moves into its seat. Only CSS decides
 * where the ball is, so it is in the right place before the code is loaded.
 */
export function ThemePicker() {
    const currentChoice = useThemeChoice();
    const name = useId();

    return (
        <fieldset className="relative flex h-9 items-center rounded-full border border-input bg-muted px-0.75 has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-ring">
            <legend className="sr-only">Theme</legend>

            <span
                data-theme-knob
                aria-hidden="true"
                className="absolute left-1.75 size-7 rounded-full bg-foreground transition-transform duration-300 ease-settle motion-reduce:transition-none theme-light:translate-x-9 theme-dark:translate-x-18"
            />

            {options.map(({ choice, label, Icon, iconColor }) => (
                <label
                    key={choice}
                    title={label}
                    className="relative grid h-11 w-9 cursor-pointer place-items-center"
                >
                    <input
                        type="radio"
                        name={name}
                        value={choice}
                        checked={currentChoice === choice}
                        onChange={() => chooseTheme(choice)}
                        className="absolute inset-0 cursor-pointer opacity-0"
                    />

                    <Icon
                        aria-hidden="true"
                        className={cn("pointer-events-none size-4", iconColor)}
                    />
                    <span className="sr-only">{label}</span>
                </label>
            ))}
        </fieldset>
    );
}
