import { useMutationState } from "@tanstack/react-query";
import { cn } from "cn";
import { WithFullStop } from "@/components/full-stop";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { chooseTheme, type Theme, useTheme } from "@/lib/theme";
import { SAVE_THEME_KEY } from "../mutations";
import { useAccount } from "../session/login-watcher";
import { ThemePicture } from "./theme-picture";

/** CSS shows the marks, so the right theme has them before our code is loaded. */
const themes: { theme: Theme; name: string; mark: string }[] = [
    { theme: "light", name: "Light", mark: "dark:hidden" },
    { theme: "dark", name: "Dark", mark: "hidden dark:inline-block" },
];

/** Two pictures of the app. A click changes the page at once, and "AccountTheme" saves it. */
export function ThemePicker() {
    const current = useTheme();
    const { name: userName } = useAccount();

    return (
        <fieldset aria-describedby="theme-help" className="max-w-3xl">
            <legend className="font-display text-xl font-bold tracking-tight">
                Theme
            </legend>

            <p
                id="theme-help"
                className="mt-1 max-w-prose text-pretty text-muted-foreground"
            >
                <span className="in-data-theme:hidden">
                    Until you choose, VeryPlace uses the theme of your device.
                </span>{" "}
                Your choice counts on all your devices.
            </p>

            <div className="mt-6 grid grid-cols-2 gap-5 md:gap-8">
                {themes.map(({ theme, name, mark }) => (
                    <label
                        key={theme}
                        className="group relative cursor-pointer rounded-lg outline-offset-8 outline-ring has-focus-visible:outline-2"
                    >
                        <input
                            type="radio"
                            name="theme"
                            checked={current === theme}
                            readOnly
                            // Not "onChange", so the user can also keep the theme of the device.
                            onClick={() => chooseTheme(theme)}
                            className="sr-only"
                        />

                        <span className="relative block">
                            <ThemePicture theme={theme} userName={userName} />
                            <span
                                className={cn(
                                    "absolute -inset-0.5 rounded-[0.625rem] border-3 border-primary",
                                    mark,
                                )}
                            />
                        </span>

                        <span className="mt-4 block font-display text-2xl font-bold tracking-tight">
                            <WithFullStop
                                ballClassName={cn(
                                    "motion-safe:animate-drop",
                                    mark,
                                )}
                            >
                                {name}
                            </WithFullStop>
                        </span>
                    </label>
                ))}
            </div>

            <NotSavedYet />
        </fieldset>
    );
}

/** The page already has the new theme, so the user cannot see that the account does not. */
function NotSavedYet() {
    const lastStatus = useMutationState({
        filters: { mutationKey: SAVE_THEME_KEY },
        select: (mutation) => mutation.state.status,
    }).at(-1);

    if (lastStatus !== "error") {
        return null;
    }

    return (
        <Alert variant="warning" className="mt-8 motion-safe:animate-appear">
            <AlertTitle>Not saved in your account yet</AlertTitle>
            <AlertDescription>
                This device already uses the theme. Your other devices get it
                when we can reach your account again.
            </AlertDescription>
        </Alert>
    );
}
